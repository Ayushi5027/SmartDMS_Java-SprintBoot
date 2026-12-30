package com.smartdms.osgi.runner;

import org.apache.felix.framework.Felix;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.ServiceReference;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * Boots Apache Felix 7.0.5, starts Felix SCR + Module 3 bundles,
 * prints bundle states (lb), and demonstrates dynamic stop/start binding.
 */
public class SmartDmsOsgiRunner {

    public static void main(String[] args) throws Exception {
        Path cacheDir = Files.createTempDirectory("smartdms-felix-cache");
        Map<String, String> config = new HashMap<>();
        config.put(Constants.FRAMEWORK_STORAGE, cacheDir.toAbsolutePath().toString());
        config.put(Constants.FRAMEWORK_STORAGE_CLEAN, Constants.FRAMEWORK_STORAGE_CLEAN_ONFIRSTINIT);
        config.put(Constants.FRAMEWORK_SYSTEMPACKAGES_EXTRA,
                "org.apache.pdfbox;version=\"3.0.3\"," +
                "org.apache.pdfbox.pdmodel;version=\"3.0.3\"," +
                "org.apache.pdfbox.text;version=\"3.0.3\"");

        Felix felix = new Felix(config);
        felix.init();
        felix.start();
        BundleContext ctx = felix.getBundleContext();

        // Install all runtime dependency bundles first, then start non-fragment bundles
        Path depsDir = findDepsDir();
        java.util.List<Bundle> depBundles = new java.util.ArrayList<>();
        try (var stream = Files.list(depsDir)) {
            for (Path jar : stream.filter(p -> p.toString().endsWith(".jar")).sorted().toList()) {
                depBundles.add(ctx.installBundle(jar.toUri().toString()));
            }
        }
        for (Bundle b : depBundles) {
            if (b.getHeaders().get(Constants.FRAGMENT_HOST) == null) {
                b.start();
            }
        }

        // Install Module 3 bundles (ifce -> impl -> client)
        Bundle ifceBundle = ctx.installBundle(findBundleJar("smartdms-search-ifce").toUri().toString());
        Bundle implBundle = ctx.installBundle(findBundleJar("smartdms-search-impl").toUri().toString());
        Bundle clientBundle = ctx.installBundle(findBundleJar("smartdms-search-client").toUri().toString());

        ifceBundle.start();
        implBundle.start();
        clientBundle.start();

        // Give SCR a brief moment to complete async activation if any
        Thread.sleep(500);

        printBundleTable(ctx, "Initial Bundle List (lb)");

        // Dynamic Service Binding Demo (TO3-09): stop impl bundle -> lostService, start -> gotService
        System.out.println("\n=== Dynamic Service Binding Test (Stopping com.smartdms.osgi.search.impl) ===");
        implBundle.stop();
        Thread.sleep(300);
        printBundleTable(ctx, "Bundle List After Stopping impl");

        System.out.println("\n=== Dynamic Service Binding Test (Restarting com.smartdms.osgi.search.impl) ===");
        implBundle.start();
        Thread.sleep(500);
        printBundleTable(ctx, "Bundle List After Restarting impl");

        felix.stop();
        felix.waitForStop(5000);
    }

    private static Path findDepsDir() {
        Path p1 = Paths.get("smartdms-osgi-runner", "target", "osgi-deps");
        if (Files.isDirectory(p1)) return p1.toAbsolutePath();
        Path p2 = Paths.get("target", "osgi-deps");
        if (Files.isDirectory(p2)) return p2.toAbsolutePath();
        throw new IllegalStateException("Cannot find target/osgi-deps. Run 'mvnw.cmd package' first.");
    }

    private static Path findBundleJar(String moduleName) {
        Path p1 = Paths.get(moduleName, "target", moduleName + "-1.0.0.jar");
        if (Files.exists(p1)) return p1.toAbsolutePath();
        Path p2 = Paths.get("osgi-smartdms", moduleName, "target", moduleName + "-1.0.0.jar");
        if (Files.exists(p2)) return p2.toAbsolutePath();
        throw new IllegalStateException("Cannot find bundle JAR for " + moduleName);
    }

    private static void printBundleTable(BundleContext ctx, String title) throws Exception {
        System.out.println("\n--- " + title + " ---");
        System.out.printf("%-4s | %-10s | %s%n", "ID", "State", "SymbolicName");
        System.out.println("-----+------------+------------------------------------");
        for (Bundle b : ctx.getBundles()) {
            System.out.printf("%-4d | %-10s | %s (%s)%n",
                    b.getBundleId(), stateName(b.getState()), b.getSymbolicName(), b.getVersion());
        }
        ServiceReference<?>[] refs = ctx.getAllServiceReferences(null, null);
        int count = refs != null ? refs.length : 0;
        System.out.println("Registered OSGi services count: " + count);
    }

    private static String stateName(int state) {
        return switch (state) {
            case Bundle.ACTIVE -> "ACTIVE";
            case Bundle.RESOLVED -> "RESOLVED";
            case Bundle.INSTALLED -> "INSTALLED";
            case Bundle.STARTING -> "STARTING";
            case Bundle.STOPPING -> "STOPPING";
            default -> "UNINSTALLED";
        };
    }
}
