package com.efkrdnz.magical.magic.apex;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CatastropheTimelineTest {
    @Test
    void boundariesBelongToTheNewPhase() {
        var timeline = new CatastropheTimeline(new CatastropheTimeline.Length("warning", 60),
                new CatastropheTimeline.Length("strike", 10), new CatastropheTimeline.Length("standing", 200),
                new CatastropheTimeline.Length("silence", 30));
        assertEquals("warning", timeline.phaseAt(59).name());
        assertEquals("strike", timeline.phaseAt(60).name());
        assertEquals(0, timeline.into(60));
        assertEquals("standing", timeline.phaseAt(70).name());
        assertEquals("silence", timeline.phaseAt(270).name());
        assertEquals(300, timeline.total());
    }
}
