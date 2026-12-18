package com.project.dnd_companion.ingestion;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineNode;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Component;

import com.project.dnd_companion.config.IngestionProperties;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class SrdDocumentReader {
    
   private final IngestionProperties properties;

    public List<Document> read() {
        var pdf = new FileSystemResource(properties.srdPath());
        TreeMap<Integer, List<String>> sectionsByPage = readSections(pdf);
        return readPages(pdf).stream()
                .map(page -> withSection(page, sectionsByPage))
                .toList();
    }

    private List<Document> readPages(FileSystemResource pdf) {
        try (PDDocument document = Loader.loadPDF(pdf.getFile())) {
            var stripper = new PDFTextStripper();
            var pages = new ArrayList<Document>();
            for (int pageNumber = 1; pageNumber <= document.getNumberOfPages(); pageNumber++) {
                stripper.setStartPage(pageNumber);
                stripper.setEndPage(pageNumber);
                String text = joinHyphenatedWords(stripper.getText(document)).strip();
                if (!text.isEmpty()) {
                    pages.add(new Document(text, new HashMap<>(Map.of(
                            "page_number", pageNumber,
                            "file_name", pdf.getFilename()))));
                }
            }
            return pages;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the SRD pages", e);
        }
    }

    private static String joinHyphenatedWords(String text) {
        return text.replaceAll("-\\R(?=\\p{Ll})", "");
    }

    private Document withSection(Document page, TreeMap<Integer, List<String>> sectionsByPage){
        int pageNumber = (int) page.getMetadata()
            .get("page_number");
        List<String> ownSections = sectionsByPage.get(pageNumber);
        if(ownSections != null){
            page.getMetadata().put("section", String.join(" | ", ownSections));
        }else{
            Map.Entry<Integer, List<String>> previous = sectionsByPage.lowerEntry(pageNumber);
            if(previous != null){
                page.getMetadata().put("section", previous.getValue().getLast());
            }
        }
        return page;
    }


    private TreeMap<Integer, List<String>> readSections(FileSystemResource pdf){
        try (PDDocument document = Loader.loadPDF(pdf.getFile())) {
            var sections = new TreeMap<Integer, List<String>>();
            var outline = document.getDocumentCatalog().getDocumentOutline();
            if (outline != null && outline.getFirstChild() != null){
                collect(outline.getFirstChild(), "", document, sections);
            }
            return sections;
        } catch(IOException e){
            throw new UncheckedIOException("Could not read the SRD outline", e);
        }
    }

    private void collect(PDOutlineNode node, String parentPath, 
        PDDocument document, TreeMap<Integer, List<String>> sections) throws IOException{
            for(PDOutlineItem item : node.children()){
                String path = parentPath.isEmpty() ? 
                    item.getTitle() : parentPath + " > " + item.getTitle();
                var page = item.findDestinationPage(document);
                if(page != null) {
                    int pageNumber = document.getPages().indexOf(page) + 1;
                    sections.computeIfAbsent(pageNumber, key -> new ArrayList<>())
                        .add(path);
                }
                collect(item, path, document, sections);
            }
    }

}
