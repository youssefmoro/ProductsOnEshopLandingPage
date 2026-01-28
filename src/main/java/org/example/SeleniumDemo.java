package org.example;

import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.logging.LogEntries;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public class SeleniumDemo {

    static WebDriver driver;
    static WebDriverWait wait;

    static String url = "https://www.etisalat.eg/eshop2/#/";

    // ================= MAIN =================

    public static void main(String[] args) {

        System.out.println("\n================ STARTING UI TEST SUITE ================\n");

        setupDriver();
        waitForAngularAndProducts();
        scrollToLoadProducts();

        scrapeProductsWithPrices();
        findCorruptedProducts();
        findBrokenImages();
        findBrokenLinks();
        captureJsErrors();

        tearDown();

        System.out.println("\n================ TEST SUITE FINISHED ================\n");
    }

    // ================= SETUP =================

    public static void setupDriver() {

        ChromeOptions options = new ChromeOptions();
        options.setCapability("goog:loggingPrefs", Map.of("browser", "ALL"));

        driver = new ChromeDriver(options);
        driver.manage().window().maximize();
        driver.get(url);

        wait = new WebDriverWait(driver, Duration.ofSeconds(60));
    }

    // ================= WAIT FOR ANGULAR =================

    public static void waitForAngularAndProducts() {

        System.out.println("Waiting for Angular app to load...");

        // Wait for router outlet
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.tagName("app-root")
        ));

        // Wait for swiper container
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.cssSelector(".swiper-wrapper")
        ));

        // Wait for at least one product card
        wait.until(driver -> driver.findElements(By.cssSelector("a.card")).size() > 0);

        System.out.println("Angular loaded. Products detected.");
    }

    // ================= SCROLL =================

    public static void scrollToLoadProducts() {

        JavascriptExecutor js = (JavascriptExecutor) driver;

        for (int i = 0; i < 10; i++) {
            js.executeScript("window.scrollTo(0, document.body.scrollHeight)");
            sleep(2500);
        }
    }

    // ================= PRODUCTS =================

    public static void scrapeProductsWithPrices() {

        System.out.println("\n=========== PRODUCTS ===========\n");

        List<WebElement> products = driver.findElements(By.cssSelector("a.card"));

        int index = 1;

        for (WebElement product : products) {
            try {
                String name = product.findElement(By.cssSelector(".card-title")).getText();
                String price = product.findElement(By.tagName("h3")).getText();
                String oldPrice = getTextIfExists(product, "del");

                System.out.println(index++ + ") " + name);
                System.out.println("   Price     : " + price);
                System.out.println("   Old Price : " + oldPrice);
                System.out.println("----------------------------------");

            } catch (Exception ignored) {}
        }

        System.out.println("\nTotal products found: " + products.size());
    }

    // ================= CORRUPTED PRODUCTS =================

    public static void findCorruptedProducts() {

        System.out.println("\n=========== CORRUPTED PRODUCTS ===========\n");

        List<WebElement> products = driver.findElements(By.cssSelector("a.card"));
        int corruptedCount = 0;

        for (WebElement product : products) {
            try {
                String name = product.findElement(By.cssSelector(".card-title")).getText();
                String price = getTextIfExists(product, "h3");
                String oldPrice = getTextIfExists(product, "del");

                WebElement img = product.findElement(By.tagName("img"));
                String imgSrc = img.getAttribute("src");

                if (imgSrc.startsWith("/")) {
                    imgSrc = "https://www.etisalat.eg" + imgSrc;
                }

                boolean corrupted = false;

                if (price.equals("NOT FOUND")) corrupted = true;
                if (!oldPrice.equals("NOT FOUND") && oldPrice.equals(price)) corrupted = true;
                if (isBrokenLink(imgSrc)) corrupted = true;

                if (corrupted) {
                    corruptedCount++;
                    System.out.println("Product : " + name);
                    System.out.println("Price   : " + price);
                    System.out.println("Old     : " + oldPrice);
                    System.out.println("Image   : " + imgSrc);
                    System.out.println("----------------------------------");
                }

            } catch (Exception ignored) {}
        }

        System.out.println("\nTotal corrupted products: " + corruptedCount);
    }

    // ================= BROKEN IMAGES =================

    public static void findBrokenImages() {

        System.out.println("\n=========== BROKEN IMAGES ===========\n");

        List<WebElement> images = driver.findElements(By.tagName("img"));
        int brokenCount = 0;

        for (WebElement img : images) {
            String src = img.getAttribute("src");

            if (src == null) continue;

            if (src.startsWith("/")) {
                src = "https://www.etisalat.eg" + src;
            }

            if (!src.startsWith("http")) continue;

            if (isBrokenLink(src)) {
                brokenCount++;
                System.out.println("Broken image: " + src);
            }
        }

        System.out.println("\nTotal broken images: " + brokenCount);
    }

    // ================= BROKEN LINKS =================

    public static void findBrokenLinks() {

        System.out.println("\n=========== BROKEN LINKS ===========\n");

        List<WebElement> links = driver.findElements(By.tagName("a"));
        int brokenCount = 0;

        for (WebElement link : links) {
            String href = link.getAttribute("href");

            if (href == null || !href.startsWith("http")) continue;

            if (isBrokenLink(href)) {
                brokenCount++;
                System.out.println("Broken link: " + href);
            }
        }

        System.out.println("\nTotal broken links: " + brokenCount);
    }

    // ================= JS ERRORS =================

    public static void captureJsErrors() {

        System.out.println("\n=========== JS ERRORS ===========\n");

        LogEntries logs = driver.manage().logs().get(LogType.BROWSER);
        int errorCount = 0;

        for (LogEntry log : logs) {
            if (log.getLevel().toString().equals("SEVERE")) {
                errorCount++;
                System.out.println("JS Error: " + log.getMessage());
            }
        }

        System.out.println("\nTotal JS errors: " + errorCount);
    }

    // ================= HELPERS =================

    private static String getTextIfExists(WebElement parent, String css) {
        try {
            return parent.findElement(By.cssSelector(css)).getText();
        } catch (Exception e) {
            return "NOT FOUND";
        }
    }

    private static boolean isBrokenLink(String link) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(link).openConnection();
            conn.setConnectTimeout(5000);
            conn.connect();
            int code = conn.getResponseCode();
            conn.disconnect();
            return code >= 400;
        } catch (Exception e) {
            return true;
        }
    }

    private static void sleep(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {}
    }

    public static void tearDown() {
        if (driver != null) driver.quit();
    }
}
