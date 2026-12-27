package com.example.udaraku.core.data;

import androidx.annotation.NonNull;

/**
 * Lightweight async callback contract so Java feature slices can communicate cleanly
 * without coupling to specific networking or Firebase libraries.
 */
public interface DataCallback<T> {
    void onSuccess(@NonNull T data);

    void onError(@NonNull String errorMessage);
}
