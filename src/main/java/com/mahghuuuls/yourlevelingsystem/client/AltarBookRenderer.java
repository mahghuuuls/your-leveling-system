package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.Tags;
import net.minecraft.client.model.ModelBook;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

/**
 * The book that floats over each altar (REQ-060): it turns slowly, turns toward and opens for the
 * nearest player within 3 blocks, and flips its pages. The motion follows the vanilla enchanting
 * table book; the texture is this mod's own. The motion lives here, one record per altar, advanced
 * once per game tick, so the altar's tile entity holds nothing and never ticks on the server.
 */
final class AltarBookRenderer extends TileEntitySpecialRenderer<TileEntity> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(Tags.MOD_ID, "textures/entity/altar_book.png");

    /** How far above the block's base the book floats, in blocks. */
    private static final float HEIGHT = 1.1F;

    private static final float TWO_PI = (float) Math.PI * 2.0F;

    private final ModelBook model = new ModelBook();

    private final Map<TileEntity, Book> books = new WeakHashMap<TileEntity, Book>();

    @Override
    public void render(TileEntity altar, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        World world = altar.getWorld();
        if (world == null) {
            return;
        }
        Book book = books.get(altar);
        if (book == null) {
            book = new Book(altar.getPos().toLong());
            books.put(altar, book);
        }
        book.advanceTo(world, altar, world.getTotalWorldTime());

        GlStateManager.pushMatrix();
        float time = book.ticks + partialTicks;
        GlStateManager.translate((float) x + 0.5F, (float) y + HEIGHT + MathHelper.sin(time * 0.08F) * 0.04F, (float) z + 0.5F);
        float turn = wrap(book.rotation - book.rotationPrev);
        float rotation = book.rotationPrev + turn * partialTicks;
        GlStateManager.rotate(-rotation * (180F / (float) Math.PI), 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(80.0F, 0.0F, 0.0F, 1.0F);
        bindTexture(TEXTURE);
        float flip = book.flipPrev + (book.flip - book.flipPrev) * partialTicks;
        float right = page(flip + 0.25F);
        float left = page(flip + 0.75F);
        float spread = book.spreadPrev + (book.spread - book.spreadPrev) * partialTicks;
        GlStateManager.enableCull();
        model.render((Entity) null, time, right, left, spread, 0.0F, 0.0625F);
        GlStateManager.popMatrix();
    }

    private static float page(float value) {
        float page = (value - MathHelper.fastFloor(value)) * 1.6F - 0.3F;
        return MathHelper.clamp(page, 0.0F, 1.0F);
    }

    private static float wrap(float angle) {
        while (angle >= Math.PI) {
            angle -= TWO_PI;
        }
        while (angle < -Math.PI) {
            angle += TWO_PI;
        }
        return angle;
    }

    /**
     * Rune particles: they start around and below the book and fly into it, more while a player is
     * near. The game's particle setting applies (Minimal shows none).
     */
    private static void runes(World world, TileEntity altar, boolean near, Random random) {
        if (random.nextFloat() >= (near ? 0.6F : 0.3F)) {
            return;
        }
        double x = altar.getPos().getX() + 0.5;
        double y = altar.getPos().getY() + HEIGHT + 0.1;
        double z = altar.getPos().getZ() + 0.5;
        world.spawnParticle(EnumParticleTypes.ENCHANTMENT_TABLE, x, y, z,
                (random.nextDouble() - 0.5) * 2.4, -random.nextDouble() * 0.9 - 0.3, (random.nextDouble() - 0.5) * 2.4);
    }

    /** One altar's book motion, as the vanilla enchanting table keeps it. */
    private static final class Book {

        private final Random random;
        private long lastTick = Long.MIN_VALUE;
        int ticks;
        float rotation;
        float rotationPrev;
        float target;
        float spread;
        float spreadPrev;
        float flip;
        float flipPrev;
        float flipTarget;
        float flipSpeed;

        Book(long seed) {
            random = new Random(seed);
            target = random.nextFloat() * TWO_PI;
            rotation = target;
            rotationPrev = target;
        }

        /** Runs the ticks since the last frame; after a long pause only the last few, so nothing jumps. */
        void advanceTo(World world, TileEntity altar, long now) {
            if (lastTick == Long.MIN_VALUE || now < lastTick) {
                lastTick = now - 1;
            }
            long steps = Math.min(now - lastTick, 20);
            for (long i = 0; i < steps; i++) {
                tick(world, altar);
            }
            lastTick = now;
        }

        private void tick(World world, TileEntity altar) {
            spreadPrev = spread;
            rotationPrev = rotation;
            double centerX = altar.getPos().getX() + 0.5;
            double centerZ = altar.getPos().getZ() + 0.5;
            EntityPlayer player = world.getClosestPlayer(centerX, altar.getPos().getY() + 0.5, centerZ, 3.0, false);
            if (player != null) {
                target = (float) MathHelper.atan2(player.posZ - centerZ, player.posX - centerX);
                spread += 0.1F;
                if (spread < 0.5F || random.nextInt(40) == 0) {
                    float before = flipTarget;
                    do {
                        flipTarget += random.nextInt(4) - random.nextInt(4);
                    } while (before == flipTarget);
                }
            } else {
                target += 0.02F;
                spread -= 0.1F;
            }
            rotation = wrap(rotation);
            target = wrap(target);
            rotation += wrap(target - rotation) * 0.4F;
            spread = MathHelper.clamp(spread, 0.0F, 1.0F);
            ticks++;
            runes(world, altar, player != null, random);
            flipPrev = flip;
            float step = MathHelper.clamp((flipTarget - flip) * 0.4F, -0.2F, 0.2F);
            flipSpeed += (step - flipSpeed) * 0.9F;
            flip += flipSpeed;
        }
    }
}
