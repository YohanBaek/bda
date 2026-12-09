package com.ibc.bda.document;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Controlled catalogue errors retain their code in the common input-preserving popup response. */
public final class FieldCatalogError extends ResponseStatusException {
 private final String code;
 public FieldCatalogError(HttpStatus status,String code,String message){super(status,code+": "+message);this.code=code;}
 public String code(){return code;}
}
