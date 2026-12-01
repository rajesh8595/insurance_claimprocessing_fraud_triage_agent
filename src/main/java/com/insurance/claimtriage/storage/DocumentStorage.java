package com.insurance.claimtriage.storage;

/** Where uploaded claim documents are kept. */
public interface DocumentStorage {

    void put(String key, byte[] content, String contentType);

    byte[] get(String key);
}
