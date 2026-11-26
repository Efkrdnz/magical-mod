package com.efkrdnz.magical.client.kinesis;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** What a Telekinesis wheel offers: the Holds of a hand with something in it, or the stances of empty ones. */
interface WheelPage {
    /** A line under the wheel about the choice selected, bright when it can be used now. */
    record Line(Component text, boolean usable) {}

    int size();

    /** What is chosen now. */
    int current();

    ResourceLocation icon(int i);

    Component name(int i);

    /** Whether it can do anything now; the wheel greys what cannot. */
    boolean works(int i);

    /** Two at most: the name is drawn above them. */
    List<Line> lines(int i);

    /** Take it: told to the server, and written down here. */
    void choose(int i);
}
