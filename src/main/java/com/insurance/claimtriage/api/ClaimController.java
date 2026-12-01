package com.insurance.claimtriage.api;

import com.insurance.claimtriage.api.dto.AdjusterReviewRequest;
import com.insurance.claimtriage.api.dto.ClaimResponse;
import com.insurance.claimtriage.domain.Claim;
import com.insurance.claimtriage.domain.ClaimStatus;
import com.insurance.claimtriage.domain.DocumentType;
import com.insurance.claimtriage.domain.model.AdjusterDecision;
import com.insurance.claimtriage.service.ClaimService;
import com.insurance.claimtriage.service.UploadedDocument;
import com.insurance.claimtriage.workflow.ClaimWorkflowGateway;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimService claims;
    private final ClaimWorkflowGateway workflows;

    public ClaimController(ClaimService claims, ClaimWorkflowGateway workflows) {
        this.claims = claims;
        this.workflows = workflows;
    }

    /** Accepts a claim and its documents. Processing is asynchronous: poll {@code GET /api/claims/{id}}. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ClaimResponse submit(@RequestParam String policyNumber,
                                @RequestParam String claimType,
                                @RequestPart MultipartFile claimForm,
                                @RequestPart(required = false) List<MultipartFile> bills,
                                @RequestPart(required = false) List<MultipartFile> photos) throws IOException {
        List<UploadedDocument> uploads = new ArrayList<>();
        uploads.add(toUpload(DocumentType.CLAIM_FORM, claimForm));
        for (MultipartFile bill : bills == null ? List.<MultipartFile>of() : bills) {
            uploads.add(toUpload(DocumentType.HOSPITAL_BILL, bill));
        }
        for (MultipartFile photo : photos == null ? List.<MultipartFile>of() : photos) {
            uploads.add(toUpload(DocumentType.DAMAGE_PHOTO, photo));
        }
        return ClaimResponse.from(claims.submit(policyNumber, claimType, uploads));
    }

    @GetMapping("/{claimId}")
    public ClaimResponse get(@PathVariable UUID claimId) {
        return ClaimResponse.from(claims.get(claimId));
    }

    /** The adjuster's verdict on a routed claim; resumes the waiting workflow. */
    @PostMapping("/{claimId}/review")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void review(@PathVariable UUID claimId, @RequestBody AdjusterReviewRequest request) {
        Claim claim = claims.get(claimId);
        if (claim.getStatus() != ClaimStatus.PENDING_ADJUSTER) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Claim is not awaiting adjuster review (status " + claim.getStatus() + ")");
        }
        if (request.approved() && request.approvedAmount() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "approvedAmount is required when approving");
        }
        workflows.submitAdjusterDecision(claimId, new AdjusterDecision(request.approved(),
                request.approvedAmount(), request.adjusterId(), request.notes()));
    }

    private static UploadedDocument toUpload(DocumentType type, MultipartFile file) throws IOException {
        if (file.getContentType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Missing content type for " + file.getOriginalFilename());
        }
        return new UploadedDocument(type, file.getOriginalFilename(), file.getContentType(), file.getBytes());
    }
}
