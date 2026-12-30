package com.ayushi.smartdms;

import com.ayushi.smartdms.model.Document;
import com.ayushi.smartdms.model.DocumentStatus;
import com.ayushi.smartdms.model.SavedSearch;
import com.ayushi.smartdms.model.User;
import com.ayushi.smartdms.model.Role;
import com.ayushi.smartdms.repository.DocumentRepository;
import com.ayushi.smartdms.repository.SavedSearchRepository;
import com.ayushi.smartdms.repository.UserRepository;
import com.ayushi.smartdms.service.OcrService;
import com.ayushi.smartdms.service.SearchService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:module3test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class Module3SearchTests {

    @Autowired
    private SearchService searchService;

    @Autowired
    private OcrService ocrService;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private SavedSearchRepository savedSearchRepository;

    @Autowired
    private UserRepository userRepository;

    private User testUser;

    @BeforeEach
    void setUp() {
        savedSearchRepository.deleteAll();
        documentRepository.deleteAll();
        userRepository.deleteAll();

        User user = new User();
        user.setName("Test User");
        user.setEmail("module3@smartdms.test");
        user.setRole(Role.EMPLOYEE);
        testUser = userRepository.save(user);

        Document doc1 = new Document();
        doc1.setTitle("Q4 Budget Invoice");
        doc1.setDescription("Quarterly vendor invoice");
        doc1.setCategory("Finance");
        doc1.setFileName("invoice.pdf");
        doc1.setFileType("application/pdf");
        doc1.setStatus(DocumentStatus.APPROVED);
        doc1.setUploadedAt(LocalDateTime.now());
        doc1.setUploadedBy(testUser);
        doc1.setExtractedText("Total payable amount RM 15000 for cloud infrastructure");
        doc1.setTags(List.of("urgent", "q4"));
        doc1.setMetadata(Map.of("department", "Engineering", "region", "MY"));
        documentRepository.save(doc1);

        Document doc2 = new Document();
        doc2.setTitle("Employee Onboarding Guide");
        doc2.setDescription("HR handbook for new hires");
        doc2.setCategory("HR");
        doc2.setFileName("guide.txt");
        doc2.setFileType("text/plain");
        doc2.setStatus(DocumentStatus.UPLOADED);
        doc2.setUploadedAt(LocalDateTime.now().minusDays(10));
        doc2.setUploadedBy(testUser);
        doc2.setExtractedText("Welcome to the company security orientation");
        doc2.setTags(List.of("onboarding"));
        doc2.setMetadata(Map.of("department", "HR"));
        documentRepository.save(doc2);
    }

    @Test
    void ocrExtractsTextFromTxtAndPdf(@TempDir Path tempDir) throws Exception {
        Path txtFile = tempDir.resolve("sample.txt");
        Files.writeString(txtFile, "Confidential audit clause 42");
        assertThat(ocrService.extractText(txtFile, "text/plain", "sample.txt"))
                .contains("Confidential audit clause 42");

        Path pdfFile = tempDir.resolve("sample.pdf");
        try (PDDocument pdf = new PDDocument()) {
            PDPage page = new PDPage();
            pdf.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(pdf, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText("SmartDMS PDF OCR Test");
                cs.endText();
            }
            pdf.save(pdfFile.toFile());
        }
        assertThat(ocrService.extractText(pdfFile, "application/pdf", "sample.pdf"))
                .contains("SmartDMS PDF OCR Test");
    }

    @Test
    void fullTextSearchMatchesExtractedOcrContent() {
        List<Document> results = searchService.fullTextSearch("cloud infrastructure");
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getTitle()).isEqualTo("Q4 Budget Invoice");
    }

    @Test
    void advancedSearchFiltersByMultipleCriteria() {
        List<Document> results = searchService.advancedSearch(
                "payable", "Finance", DocumentStatus.APPROVED,
                null, null, null, "pdf", testUser.getId(),
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(1)
        );
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getTitle()).isEqualTo("Q4 Budget Invoice");
    }

    @Test
    void searchByTagAndMetadataReturnsMatchingDocuments() {
        assertThat(searchService.searchByTag("URGENT"))
                .extracting(Document::getTitle)
                .containsExactly("Q4 Budget Invoice");

        assertThat(searchService.searchByMetadata("department", "Engineering"))
                .extracting(Document::getTitle)
                .containsExactly("Q4 Budget Invoice");
    }

    @Test
    void savedSearchCanBeCreatedExecutedAndDeleted() {
        SavedSearch saved = new SavedSearch();
        saved.setName("Approved Finance Urgent");
        saved.setCategory("Finance");
        saved.setStatus(DocumentStatus.APPROVED);
        saved.setTag("urgent");

        SavedSearch created = searchService.saveSearch(saved, testUser.getId());
        assertThat(created.getId()).isNotNull();
        assertThat(searchService.getSavedSearches(testUser.getId())).hasSize(1);

        List<Document> results = searchService.runSavedSearch(created.getId());
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getTitle()).isEqualTo("Q4 Budget Invoice");

        searchService.deleteSavedSearch(created.getId());
        assertThat(searchService.getSavedSearches(testUser.getId())).isEmpty();
    }
}
