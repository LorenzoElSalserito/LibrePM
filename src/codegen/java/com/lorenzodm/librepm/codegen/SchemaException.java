package com.lorenzodm.librepm.codegen;

/** A schema file that does not satisfy the metamodel contract. */
public class SchemaException extends RuntimeException {
    public SchemaException(String message) {
        super(message);
    }
}
