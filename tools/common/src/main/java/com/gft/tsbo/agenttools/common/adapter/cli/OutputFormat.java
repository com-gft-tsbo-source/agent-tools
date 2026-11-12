package com.gft.tsbo.agenttools.common.adapter.cli;

import com.gft.tsbo.agenttools.common.domain.ToolException;

import java.util.Locale;

/** The stdout format: JSON by default, JSON Lines for Set generators, text or Markdown for humans. */
public enum OutputFormat {
    JSON, JSONL, TEXT, MD;

    public static OutputFormat parse(String value) {
        try {
            return valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ToolException.usage("--format must be json, jsonl, text or md, not '" + value + "'.");
        }
    }
}
