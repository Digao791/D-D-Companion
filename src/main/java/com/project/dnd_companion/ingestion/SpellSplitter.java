package com.project.dnd_companion.ingestion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

/**
 * Turns the pages of the SRD spell chapter into one Document per spell, so that each
 * spell is embedded on its own and cited by name ("Spells > Cure Wounds").
 */
@Component
public class SpellSplitter {

    static final String SPELL_CHAPTER = "Spells > Spell Descriptions";

    private static final String SCHOOL =
            "(Abjuration|Conjuration|Divination|Enchantment|Evocation|Illusion|Necromancy|Transmutation)";

    // "Level 1 Abjuration (Cleric, Paladin)" or "Evocation Cantrip (Sorcerer, Wizard)"
    private static final Pattern SPELL_HEADER =
            Pattern.compile("^(?:Level (\\d) " + SCHOOL + "|" + SCHOOL + " Cantrip) \\(");

    public boolean isSpellPage(Document page) {
        Object section = page.getMetadata().get("section");
        return section != null && section.toString().startsWith(SPELL_CHAPTER);
    }

    public List<Document> split(List<Document> spellPages) {
        List<Line> lines = toLines(spellPages);
        List<Integer> nameIndexes = findSpellNames(lines);

        var spells = new ArrayList<Document>();
        for (int i = 0; i < nameIndexes.size(); i++) {
            int start = nameIndexes.get(i);
            int end = i + 1 < nameIndexes.size() ? nameIndexes.get(i + 1) : lines.size();
            spells.add(toSpell(lines.subList(start, end), spellPages.getFirst()));
        }
        return spells;
    }

    private Document toSpell(List<Line> spellLines, Document anyPage) {
        Line name = spellLines.getFirst();
        Matcher header = SPELL_HEADER.matcher(spellLines.get(1).text());
        header.find();

        String text = String.join("\n", spellLines.stream().map(Line::text).toList());
        var metadata = new HashMap<String, Object>(Map.of(
                "page_number", name.page(),
                "file_name", anyPage.getMetadata().get("file_name"),
                "section", "Spells > " + name.text(),
                "spell", name.text(),
                "spell_level", header.group(1) != null ? Integer.parseInt(header.group(1)) : 0));
        return new Document(text, metadata);
    }

    // The spell name is the line right above its "Level N School (...)" header.
    private List<Integer> findSpellNames(List<Line> lines) {
        var indexes = new ArrayList<Integer>();
        for (int i = 1; i < lines.size(); i++) {
            if (SPELL_HEADER.matcher(lines.get(i).text()).find()) {
                indexes.add(i - 1);
            }
        }
        return indexes;
    }

    private List<Line> toLines(List<Document> pages) {
        var lines = new ArrayList<Line>();
        for (Document page : pages) {
            int pageNumber = (int) page.getMetadata().get("page_number");
            for (String text : page.getText().split("\\R")) {
                if (!text.isBlank()) {
                    lines.add(new Line(text.strip(), pageNumber));
                }
            }
        }
        return lines;
    }

    private record Line(String text, int page) {
    }
}