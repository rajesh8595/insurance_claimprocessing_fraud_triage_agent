package com.insurance.claimtriage.agent.extraction;

import com.insurance.claimtriage.domain.ClaimDocument;
import com.insurance.claimtriage.domain.model.ExtractedClaimData;
import com.insurance.claimtriage.storage.DocumentStorage;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;

/**
 * Agent 1 - reads claim forms, hospital bills and damage photos (OCR via a vision model)
 * and returns one structured {@link ExtractedClaimData}.
 */
@Component
public class DocumentExtractionAgent {

    private final ChatClient chatClient;
    private final DocumentStorage storage;

    public DocumentExtractionAgent(ChatClient.Builder builder, DocumentStorage storage,
                                   @Value("classpath:prompts/extraction-system.st") Resource systemPrompt) {
        this.chatClient = builder.defaultSystem(systemPrompt).build();
        this.storage = storage;
    }

    public ExtractedClaimData extract(List<ClaimDocument> documents) {
        // Tell the model which attachment is which, in the same order the files are attached.
        String manifest = documents.stream()
                .map(doc -> "- " + doc.getType() + ": " + doc.getFileName())
                .collect(Collectors.joining("\n"));

        return chatClient.prompt()
                .user(user -> {
                    user.text("Extract the claim data from the attached documents:\n{manifest}")
                            .param("manifest", manifest);
                    for (ClaimDocument doc : documents) {
                        user.media(MimeTypeUtils.parseMimeType(doc.getContentType()),
                                new ByteArrayResource(storage.get(doc.getStorageKey())));
                    }
                })
                .call()
                .entity(ExtractedClaimData.class);
    }
}
