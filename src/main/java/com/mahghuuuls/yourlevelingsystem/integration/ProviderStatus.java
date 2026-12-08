package com.mahghuuuls.yourlevelingsystem.integration;

/** Where the integration loader reports providers whose stats cannot be had. */
public interface ProviderStatus {

    /**
     * No stat of the namespace {@code provider} exists; {@code reason} says why, as a sentence part
     * such as "JAWMS is not installed".
     */
    void unavailable(String provider, String reason);

    /** Registration of {@code provider} failed: forget its stats already registered, then as {@link #unavailable}. */
    void failed(String provider, String reason);
}
