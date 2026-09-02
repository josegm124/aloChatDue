package com.meetingknowledge.backend.model;

/** Input to an LlmClient: a fully built prompt, provider-agnostic. */
public record LlmRequest(String prompt) {
}
