package com.example.scanner.utils;

import com.example.scanner.model.DocumentModel;
import java.util.List;

/**
 * Utility class to assist with document naming conventions.
 * It provides logic to ensure document names are unique within a given list.
 */
public class DocumentNameHelper {

    /**
     * Generates a unique name like "New Document 1".
     * If "New Document 1" exists in the provided list, it tries "New Document 2", and so on,
     * until a unique candidate name is found.
     *
     * @param existingDocs The list of existing documents to check for name collisions.
     * @return A unique document name string.
     */
    public static String generateUniqueName(List<DocumentModel> existingDocs) {
        String baseName = "New Document ";
        int sequence = 1;

        while (true) {
            String candidateName = baseName + sequence;
            boolean exists = false;

            // Check if any document in the list already has this name
            for (DocumentModel doc : existingDocs) {
                if (doc.name != null && doc.name.equalsIgnoreCase(candidateName)) {
                    exists = true;
                    break;
                }
            }

            if (!exists) {
                return candidateName;
            }

            // If name exists, increment and try again
            sequence++;
        }
    }
}
