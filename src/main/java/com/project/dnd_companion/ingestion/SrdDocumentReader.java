package com.project.dnd_companion.ingestion;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem;
import org.apache.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineNode;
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

    public List<Document> read(){
        var pdf = new FileSystemResource(properties.srdPath());
        TreeMap<Integer, List<String>> sectionsByPage = readSections(pdf);
        return new PagePdfDocumentReader(pdf).get().stream()
            .map(page -> withSection(page, sectionsByPage)).toList();
    }

    private Document withSection(Document page, TreeMap<Integer, List<String>> sectionsByPage){
        int pageNumber = (int) page.getMetadata()
            .get(PagePdfDocumentReader.METADATA_START_PAGE_NUMBER);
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
