package com.tabsiratube.app;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Threads {
    private static ExecutorService io, many;
    private static Handler main;

    public static synchronized ExecutorService io() {
        if (io == null) io = Executors.newFixedThreadPool(2);
        return io;
    }
    public static synchronized ExecutorService many() {
        if (many == null) many = Executors.newFixedThreadPool(4);
        return many;
    }
    public static synchronized Handler main() {
        if (main == null) main = new Handler(Looper.getMainLooper());
        return main;
    }
}
