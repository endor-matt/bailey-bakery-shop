package com.baileybakery.util;

import com.google.common.base.Strings;
import com.google.common.collect.ImmutableList;
import org.bouncycastle.util.encoders.Base64;
import org.yaml.snakeyaml.Yaml;
import io.netty.util.Version;
import java.util.List;
import java.util.Map;

public class SafeUtilityHelper {

    public static boolean isBlank(String value) {
        return Strings.isNullOrEmpty(value);
    }

    @SafeVarargs
    public static <T> List<T> immutableOf(T... items) {
        return ImmutableList.copyOf(items);
    }

    public static String base64Encode(byte[] data) {
        return Base64.toBase64String(data);
    }

    public static byte[] base64Decode(String encoded) {
        return Base64.decode(encoded);
    }

    public static String toYaml(Object data) {
        Yaml yaml = new Yaml();
        return yaml.dump(data);
    }

    public static String getNettyVersion() {
        Map<String, Version> versions = Version.identify();
        return versions.toString();
    }
}
