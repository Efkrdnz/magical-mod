package com.efkrdnz.magical.client.renderer.space;

/**
 * What a subspace vertex is, packed into the five-bit {@code kind} field of the magic vertex.
 * Mirrored by name and value in the fragment shader, which {@code SubspaceShaderAssetsTest} holds.
 */
public final class SubspaceKind {

    /** The wall: the warped grid, the haze where it stands on the world, the silhouette from outside. */
    public static final int MEMBRANE = 0;
    /** A ring running out from where something crossed the wall, or from a law as it is written. */
    public static final int RIPPLE = 1;

    /** One past the last kind, so a test can sweep them and the packer can range-check. */
    public static final int COUNT = 2;

    private SubspaceKind() {}
}
