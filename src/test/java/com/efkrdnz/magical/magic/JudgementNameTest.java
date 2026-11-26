package com.efkrdnz.magical.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.visual.MagicVisualContent;
import com.efkrdnz.magical.magic.visual.VisualProfiles;
import com.efkrdnz.magical.magic.visual.name.SkillNameStyle;
import com.efkrdnz.magical.magic.visual.name.SkillNames;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Gabriel's command is called Judgement again, and it shares the word with the Tier 4 skill it was made
 * from, so everything that shows a name has to tell them apart: the lettering, the epithet, and the
 * fusion text that names what is consumed.
 */
class JudgementNameTest {
    private static JsonObject lang;

    @BeforeAll
    static void bootstrap() throws IOException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        MagicVisualContent.init();
        try (InputStream in = JudgementNameTest.class.getResourceAsStream("/assets/magical/lang/en_us.json")) {
            lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static String text(String key) {
        assertTrue(lang.has(key), "missing " + key);
        return lang.get(key).getAsString();
    }

    @Test
    void gabrielsCommandIsCalledJudgementAndSaysWhoseItIs() {
        assertEquals("Judgement", text(MagicContent.GABRIEL_JUDGEMENT.nameKey()));
        assertEquals("Judgement", text(MagicContent.JUDGEMENT.nameKey()));
        assertTrue(text("skill.magical.gabriel_judgement.epithet").contains("Tier 5"));
    }

    @Test
    void theTwoJudgementsAreLetteredApart() {
        SkillNameStyle verdict = VisualProfiles.of(MagicContent.GABRIEL_JUDGEMENT.id()).nameStyle();
        SkillNameStyle plain = VisualProfiles.of(MagicContent.JUDGEMENT.id()).nameStyle();
        assertEquals(SkillNameStyle.Kind.SWEEP, verdict.kind());
        assertTrue(verdict.isBold());
        assertTrue(plain.plain(), "the Tier 4 Judgement must stay plain so the two read apart");
    }

    @Test
    void everySkillThatSharesANameIsKnownToShareIt() {
        Map<String, List<ResourceLocation>> byName = new HashMap<>();
        for (ResourceLocation id : MagicContent.orderedSkillIds()) {
            byName.computeIfAbsent(text(MagicContent.get(id).nameKey()), name -> new ArrayList<>()).add(id);
        }
        for (ResourceLocation id : MagicContent.orderedSkillIds()) {
            boolean shared = byName.get(text(MagicContent.get(id).nameKey())).size() > 1;
            assertEquals(shared, SkillNames.sharesName(id), id + ": chat must tag exactly the skills whose names collide");
        }
    }

    @Test
    void aChatLineSaysWhichJudgementItMeans() {
        assertEquals(List.of(5), tierTags(SkillNames.chat(MagicContent.GABRIEL_JUDGEMENT)));
        assertEquals(List.of(4), tierTags(SkillNames.chat(MagicContent.JUDGEMENT)));
        assertEquals(List.of(5), tierTags(SkillNames.chat(MagicContent.GABRIEL_PERFECT_SEAL)));
        assertEquals(List.of(4), tierTags(SkillNames.chat(MagicContent.AEGIS_PERFECT_SEAL)));
        assertEquals(List.of(), tierTags(SkillNames.chat(MagicContent.GABRIEL)), "a name nobody else bears is not tagged");
    }

    private static List<Object> tierTags(Component component) {
        List<Object> tags = new ArrayList<>();
        if (component.getContents() instanceof TranslatableContents tc && tc.getKey().equals("screen.magical.tier")) {
            tags.add(tc.getArgs()[0]);
        }
        for (Component sibling : component.getSiblings()) {
            tags.addAll(tierTags(sibling));
        }
        return tags;
    }

    @Test
    void theFusionSaysWhichJudgementItConsumes() {
        assertTrue(text("screen.magical.fusion.gabriel.requirement").contains("Judgement (Tier 4)"));
        assertTrue(text("screen.magical.fusion.gabriel.loss").contains("Judgement (Tier 4)"));
        assertEquals("Verdict", text("screen.magical.tuning.judgement_force"));
    }
}
