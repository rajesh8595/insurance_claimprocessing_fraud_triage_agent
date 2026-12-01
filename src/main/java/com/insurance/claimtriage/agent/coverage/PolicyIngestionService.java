package com.insurance.claimtriage.agent.coverage;

import java.util.List;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

/** Chunks a policy wording document (PDF, DOCX, text) and indexes it for the coverage agent. */
@Service
public class PolicyIngestionService {

    private final VectorStore vectorStore;

    public PolicyIngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public int ingest(String policyNumber, Resource wording) {
        List<Document> chunks = TokenTextSplitter.builder().build()
                .apply(new TikaDocumentReader(wording).get());
        chunks.forEach(chunk -> chunk.getMetadata().put(PolicyCoverageAgent.POLICY_NUMBER_KEY, policyNumber));
        vectorStore.add(chunks);
        return chunks.size();
    }
}
