package com.cistec.emed.app;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;

import io.quarkus.runtime.LaunchMode;
import io.quarkus.runtime.StartupEvent;

@ApplicationScoped
public class Startup {

    public void start(@Observes StartupEvent evt) {
        // sample usage: add dummy data in DEV mode
        if(LaunchMode.current() == LaunchMode.DEVELOPMENT) {
            // ...
        }
    }
}
