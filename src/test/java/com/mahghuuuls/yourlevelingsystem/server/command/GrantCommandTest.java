package com.mahghuuuls.yourlevelingsystem.server.command;

import net.minecraft.command.CommandException;
import net.minecraft.command.NumberInvalidException;
import net.minecraft.command.WrongUsageException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The argument forms of {@code /yls grant <amount> [player] [key=<grant key>]}. */
class GrantCommandTest {

    private static GrantCommand.Arguments parse(String... args) throws CommandException {
        return GrantCommand.Arguments.parse(args);
    }

    @Test
    void amountAlone() throws CommandException {
        GrantCommand.Arguments parsed = parse("500");
        assertEquals(500, parsed.amount);
        assertNull(parsed.player);
        assertNull(parsed.key);
    }

    @Test
    void amountAndKey() throws CommandException {
        GrantCommand.Arguments parsed = parse("500", "key=dragon_quest");
        assertNull(parsed.player);
        assertEquals("dragon_quest", parsed.key);
    }

    @Test
    void amountAndPlayer() throws CommandException {
        GrantCommand.Arguments parsed = parse("500", "Player2");
        assertEquals("Player2", parsed.player);
        assertNull(parsed.key);
    }

    @Test
    void amountPlayerAndKey() throws CommandException {
        GrantCommand.Arguments parsed = parse("500", "@p", "key=quest_a");
        assertEquals(500, parsed.amount);
        assertEquals("@p", parsed.player);
        assertEquals("quest_a", parsed.key);
    }

    @Test
    void wrongFormsAreUsageErrors() {
        assertThrows(WrongUsageException.class, () -> parse());
        assertThrows(WrongUsageException.class, () -> parse("500", "key="));
        assertThrows(WrongUsageException.class, () -> parse("500", "key=a", "Player2"));
        assertThrows(WrongUsageException.class, () -> parse("500", "key=a", "key=b"));
        assertThrows(WrongUsageException.class, () -> parse("500", "Player2", "Player3"));
        assertThrows(WrongUsageException.class, () -> parse("500", "Player2", "key=a", "extra"));
    }

    @Test
    void aNonNumberIsRefused() {
        assertThrows(NumberInvalidException.class, () -> parse("lots"));
    }
}
