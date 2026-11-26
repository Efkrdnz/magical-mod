package com.efkrdnz.magical.magic.service;

import java.util.UUID;
import javax.annotation.Nullable;

/** A mod-owned body that belongs to a caster and must be spared by that caster's skills. */
public interface CasterOwned {
    @Nullable UUID casterOwner();
}
