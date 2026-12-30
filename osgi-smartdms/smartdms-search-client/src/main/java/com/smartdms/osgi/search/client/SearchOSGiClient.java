package com.smartdms.osgi.search.client;

import com.smartdms.osgi.search.ifce.ISearchService;
import com.smartdms.osgi.search.model.DocumentRecord;
import com.smartdms.osgi.search.model.DocumentStatus;
import com.smartdms.osgi.search.model.SavedSearchRecord;
import com.smartdms.osgi.search.model.SearchCriteria;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.ComponentContext;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * OSGi Client component following OSGi Component Model (Slide 16):
 * context, reference, searchService + activate(), gotService(), lostService().
 */
public class SearchOSGiClient {

    private ComponentContext context;
    private ServiceReference<ISearchService> reference;
    private ISearchService searchService;

    public void activate(ComponentContext context) {
        this.context = context;
        if (reference != null) {
            this.searchService = context.locateService("searchService", reference);
        }
        System.out.println("[SearchOSGiClient] activate(ComponentContext) -> Component activated.");
        if (this.searchService != null) {
            runModule3Demo();
        }
    }

    public void gotService(ServiceReference<ISearchService> reference) {
        this.reference = reference;
        if (context != null) {
            this.searchService = context.locateService("searchService", reference);
        } else if (reference != null && reference.getBundle() != null) {
            this.searchService = reference.getBundle().getBundleContext().getService(reference);
        }
        System.out.println("[SearchOSGiClient] gotService(ServiceReference) -> Bound ISearchService from "
                + (reference != null ? reference.getBundle().getSymbolicName() : "unknown"));
    }

    public void lostService(ServiceReference<ISearchService> reference) {
        System.out.println("[SearchOSGiClient] lostService(ServiceReference) -> Unbound ISearchService.");
        if (this.reference == reference) {
            this.reference = null;
            this.searchService = null;
        }
    }

    private void runModule3Demo() {
        System.out.println("\n=== SmartDMS Module 3 (OSGi) — Feature Parity Demo (UC 1 to UC 5) ===");

        Path invoicePath = resolveSample("sample-docs/cloud-invoice.txt");
        Path policyPath = resolveSample("sample-docs/hr-policy.pdf");

        DocumentRecord doc1 = searchService.indexDocument(
                "Q4 Vendor Invoice", "Quarterly billing statement", "Finance",
                DocumentStatus.APPROVED, invoicePath, "text/plain", 1L, "Cai Ting");
        DocumentRecord doc2 = searchService.indexDocument(
                "Staff Handbook 2026", "Company guidelines", "HR",
                DocumentStatus.UPLOADED, policyPath, "application/pdf", 1L, "Cai Ting");

        // UC 1: Basic Search & Filter
        System.out.println("\n[UC 1.1] searchByTitle('invoice'): " + titlesOf(searchService.searchByTitle("invoice")));
        System.out.println("[UC 1.2] filterByCategory('Finance'): " + titlesOf(searchService.filterByCategory("Finance")));
        System.out.println("[UC 1.2] filterByStatus(APPROVED): " + titlesOf(searchService.filterByStatus(DocumentStatus.APPROVED)));

        // UC 2: OCR Text Extraction & Full-Text Search
        System.out.println("\n[UC 2.1] Extracted text from hr-policy.pdf (" + doc2.getExtractedText().length() + " chars): "
                + preview(doc2.getExtractedText()));
        System.out.println("[UC 2.2] fullTextSearch('annual leave'): " + titlesOf(searchService.fullTextSearch("annual leave")));
        DocumentRecord reExtracted = searchService.reExtractOcrText(doc2.getId());
        System.out.println("[UC 2.3] reExtractOcrText(id=" + reExtracted.getId() + ") chars=" + reExtracted.getExtractedText().length());

        // UC 4 (setup + search): Tags & Metadata
        searchService.updateTagsAndMetadata(doc1.getId(), List.of("urgent", "q4"),
                Map.of("department", "Engineering", "region", "MY"));
        searchService.updateTagsAndMetadata(doc2.getId(), List.of("onboarding", "policy"),
                Map.of("department", "HR", "year", "2026"));
        System.out.println("\n[UC 4.1] searchByTag('urgent'): " + titlesOf(searchService.searchByTag("urgent")));
        System.out.println("[UC 4.2] searchByMetadata('department', 'Engineering'): "
                + titlesOf(searchService.searchByMetadata("department", "Engineering")));

        // UC 3: Advanced Multi-Criteria Filter
        SearchCriteria criteria = new SearchCriteria();
        criteria.setCategory("Finance");
        criteria.setStatus(DocumentStatus.APPROVED);
        criteria.setTag("urgent");
        criteria.setMetadataKey("department");
        criteria.setMetadataValue("Engineering");
        criteria.setStartDate(LocalDate.now().minusDays(1));
        criteria.setEndDate(LocalDate.now().plusDays(1));
        System.out.println("\n[UC 3] advancedSearch(Finance + APPROVED + urgent + Engineering + dateRange): "
                + titlesOf(searchService.advancedSearch(criteria)));

        // UC 5: Manage Saved Searches
        SavedSearchRecord preset = new SavedSearchRecord();
        preset.setName("Engineering Urgent");
        preset.setCategory("Finance");
        preset.setStatus(DocumentStatus.APPROVED);
        preset.setTag("urgent");
        SavedSearchRecord saved = searchService.saveSearch(preset, 1L);
        System.out.println("\n[UC 5.1] saveSearch -> id=" + saved.getId() + ", name='" + saved.getName() + "'");
        System.out.println("[UC 5.2] runSavedSearch(id=" + saved.getId() + "): "
                + titlesOf(searchService.runSavedSearch(saved.getId())));
        searchService.deleteSavedSearch(saved.getId());
        System.out.println("[UC 5.3] deleteSavedSearch(id=" + saved.getId() + ") -> remaining="
                + searchService.getSavedSearches(1L).size());
    }

    private Path resolveSample(String relativePath) {
        Path direct = Paths.get(relativePath);
        if (direct.toFile().exists()) return direct;
        return Paths.get("..", relativePath);
    }

    private String titlesOf(List<DocumentRecord> list) {
        return list.stream().map(DocumentRecord::getTitle).toList().toString();
    }

    private String preview(String text) {
        if (text == null) return "";
        String clean = text.replace("\n", " ").trim();
        return clean.length() > 90 ? clean.substring(0, 90) + "..." : clean;
    }
}
