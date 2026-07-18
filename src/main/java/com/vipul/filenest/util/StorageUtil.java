package com.vipul.filenest.util;

import java.util.UUID;

public class StorageUtil {

    private StorageUtil() {}

    public static String generateStoredName(String originalName) {
        String extension = "";
        int dotIndex = originalName.lastIndexOf('.');
        if (dotIndex > 0) {
            extension = originalName.substring(dotIndex);
        }
        return UUID.randomUUID().toString().replace("-", "") + extension;
    }
}
