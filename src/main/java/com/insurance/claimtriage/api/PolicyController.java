package com.insurance.claimtriage.api;

import com.insurance.claimtriage.agent.coverage.PolicyIngestionService;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/policies")
public class PolicyController {

    private final PolicyIngestionService ingestion;

    public PolicyController(PolicyIngestionService ingestion) {
        this.ingestion = ingestion;
    }

    /** Uploads the policy wording so the coverage agent can retrieve its clauses. */
    @PostMapping(path = "/{policyNumber}/wording", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> uploadWording(@PathVariable String policyNumber, @RequestPart MultipartFile file) {
        int chunks = ingestion.ingest(policyNumber, file.getResource());
        return Map.of("policyNumber", policyNumber, "chunksIndexed", chunks);
    }
}
