package dev.template.api.common.media;

import java.util.List;

/** Storage keys to delete once the transaction that removed their rows has committed. */
record MediaObjectsDeleted(List<String> storageKeys) {}
