package com.metatracker.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.metatracker.service.ChecksumService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Iterator;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;

@Service
public class ChecksumServiceImpl implements ChecksumService {

    private final ObjectMapper objectMapper;

    /**
     * Creates a checksum service.
     *
     * @param objectMapper object mapper
     */
    public ChecksumServiceImpl(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper.copy()
                .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
    }

    /**
     * Computes the SHA-256 checksum for canonical JSON with sorted keys.
     *
     * @param payload JSON payload
     * @return lower-case hexadecimal SHA-256 checksum
     */
    @Override
    public String checksum(JsonNode payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(canonicalJson(payload).getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte value : hash) {
                hex.append(String.format("%02x", value));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", exception);
        }
    }

    /**
     * Converts JSON into a canonical string with keys sorted at every nesting level.
     *
     * @param payload JSON payload
     * @return canonical JSON string
     */
    @Override
    public String canonicalJson(JsonNode payload) {
        try {
            return objectMapper.writeValueAsString(sortNode(payload));
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Unable to canonicalize JSON payload", exception);
        }
    }

    private JsonNode sortNode(JsonNode node) {
        if (node == null || node.isNull() || node.isValueNode()) {
            return node;
        }
        if (node.isArray()) {
            ArrayNode sortedArray = objectMapper.createArrayNode();
            node.forEach(child -> sortedArray.add(sortNode(child)));
            return sortedArray;
        }
        ObjectNode sortedObject = objectMapper.createObjectNode();
        Map<String, JsonNode> sortedFields = new TreeMap<>();
        Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            sortedFields.put(field.getKey(), sortNode(field.getValue()));
        }
        sortedFields.forEach(sortedObject::set);
        return sortedObject;
    }
}
