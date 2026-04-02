package com.baileybakery.util;

import org.apache.commons.collections.Transformer;
import org.apache.commons.collections.functors.InvokerTransformer;
import org.apache.commons.collections.map.TransformedMap;
import java.util.HashMap;
import java.util.Map;

public class CollectionTransformUtil {

    public static Map<String, Object> transformOrderData(Map<String, Object> input) {
        Transformer transformer = new InvokerTransformer(
                "toString", new Class[0], new Object[0]);
        Map<String, Object> base = new HashMap<>(input);
        Map<String, Object> transformed = TransformedMap.decorate(base, null, transformer);
        transformed.putAll(input);
        return transformed;
    }
}
