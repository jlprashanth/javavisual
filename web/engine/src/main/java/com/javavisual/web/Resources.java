package com.javavisual.web;

import org.teavm.classlib.ResourceSupplier;
import org.teavm.classlib.ResourceSupplierContext;

/** Tells TeaVM to keep the member lists that the interpreters read with getResourceAsStream. */
public final class Resources implements ResourceSupplier {
    @Override
    public String[] supplyResources(ResourceSupplierContext context) {
        return new String[] { "jdk-classes.txt", "jdk-members.txt", "ts-members.txt" };
    }
}
