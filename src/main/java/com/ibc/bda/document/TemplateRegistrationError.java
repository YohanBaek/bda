package com.ibc.bda.document;

import org.springframework.http.HttpStatus;

/** Only controlled registration validation messages may be returned in the input-preserving popup. */
public final class TemplateRegistrationError extends IllegalArgumentException {
    private final HttpStatus status;
    private final String code;
    public TemplateRegistrationError(HttpStatus status,String code,String message){super(message);this.status=status;this.code=code;}
    public HttpStatus status(){return status;}
    public String code(){return code;}
    public static TemplateRegistrationError invalid(String code,String message){return new TemplateRegistrationError(HttpStatus.BAD_REQUEST,code,message);}
}
