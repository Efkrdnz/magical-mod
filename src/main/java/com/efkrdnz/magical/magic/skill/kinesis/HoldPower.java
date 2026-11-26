package com.efkrdnz.magical.magic.skill.kinesis;

/**
 * What one button of a Hold does, from the press (already paid for) until it says it is done. One is
 * made for every press, so it may keep whatever it needs to remember. It moves what is held itself, by
 * {@link KinesisHand#carry} or otherwise: while one is at work the hand does nothing else.
 */
interface HoldPower {
    enum Step {
        /** Still at it. */
        GOING,
        /** Done, and the hand still holds. */
        DONE,
        /** Done, and the hand is open. */
        OVER
    }

    /** What the hand is seen doing. */
    default KinesisHand.Phase phase() {
        return KinesisHand.Phase.HOLD;
    }

    /** Why it cannot act on what is held, as a message key; null when it can. Asked before anything is paid. */
    default String refusal(KinesisHand hand) {
        return null;
    }

    /** Lasts as long as the button is down rather than its own time. */
    default boolean held() {
        return false;
    }

    /** Takes both of the wielder's hands. */
    default boolean twoHanded() {
        return false;
    }

    /** Nothing stops it once it has begun, a status that forbids casting included. */
    default boolean binding() {
        return false;
    }

    /** Charges half its own price a second on top of the hand, while it lasts. */
    default boolean costly() {
        return false;
    }

    /** Still at it with nothing left in the hand. */
    default boolean lingers() {
        return false;
    }

    /** A notch of the scroll while it is at work, 1 up; false to let it move what is held. */
    default boolean notch(int way) {
        return false;
    }

    /** How far on it is seen to be, {@code age} ticks in. */
    default int shown(int age) {
        return age;
    }

    /** One tick, the first being {@code age} 1; {@code letGo} on the last one of a held power. */
    Step tick(KinesisHand hand, int age, boolean letGo);
}
