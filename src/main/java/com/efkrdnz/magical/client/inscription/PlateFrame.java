package com.efkrdnz.magical.client.inscription;

/**
 * Where the flat a plate is laid on is in space: a point, which way across and which way down, how far its
 * faces stand from that point, and whether it has a back.
 */
record PlateFrame(float x, float y, float z, float rightX, float rightY, float rightZ, float downX, float downY, float downZ, float half,
        boolean back) {
    /** A flat item's picture: the front of it towards +z, one sixteenth thick. */
    static final PlateFrame PICTURE = upright(0.0F, 1.0F, 0.5F, 0.5F / 16.0F, true);

    /** Upright and looking along +z, across to +x. */
    static PlateFrame upright(float x, float y, float z, float half, boolean back) {
        return new PlateFrame(x, y, z, 1.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, half, back);
    }

    /** On the front of a body's part, whose y goes down and whose front looks along -z. */
    static PlateFrame worn(float half) {
        return new PlateFrame(0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, half, false);
    }

    /** Out of the face, toward whoever looks at the front of it: down crossed with right. */
    float normalX() {
        return downY * rightZ - downZ * rightY;
    }

    float normalY() {
        return downZ * rightX - downX * rightZ;
    }

    float normalZ() {
        return downX * rightY - downY * rightX;
    }
}
