package com.openapi.mcp;

import java.net.http.HttpRequest;

interface AuthProvider {

    void apply(HttpRequest.Builder builder, String path);
}
