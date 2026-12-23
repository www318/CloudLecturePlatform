package com.cloudlecture.platform.util;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class PdfTextExtractor {

    private static final int MAX_CHARS = 1500;
    private static final String[] INTRO_PATTERNS = {
        "^第\\s*[^章\\d]*\\s*[一壹二贰三叁四肆五伍六陆柒捌玖十拾]\\s*[^章]*",           // 第X章/第X节
        "^第\\s*\\d+\\s*[^章]*",                                                        // 第X章
        "^\\s*[一二三四五六七八九十壹贰叁肆伍陆柒捌玖拾][、.）)](?!.*[章节])",             // 一、二、三
        "^\\s*\\d+[.、)](?!.*[章节])",                                                   // 1. 2.
        "^\\s*(摘要|概述|简介|关于)",                                                     // 摘要/概述/简介
        "^\\s*(目录|contents|preface|foreword|introduction)",                            // 目录/前言
        "^\\s*\\d+\\s*[-—]",                                                            // 1-
    };

    public String extractText(String pdfUrl) {
        if (pdfUrl == null || pdfUrl.isEmpty()) {
            return "";
        }

        try {
            URL url = new URL(pdfUrl);
            try (PDDocument document = PDDocument.load(url.openStream())) {
                if (!document.isEncrypted()) {
                    PDFTextStripper stripper = new PDFTextStripper();
                    String text = stripper.getText(document);
                    
                    if (text != null && !text.isEmpty()) {
                        String cleanedText = cleanText(text);
                        String introText = extractIntro(cleanedText);
                        if (introText != null && !introText.isEmpty()) {
                            return introText;
                        }
                        return truncateText(cleanedText);
                    }
                }
            }
        } catch (IOException e) {
            System.out.println("[PdfTextExtractor] Failed to extract text from PDF: " + e.getMessage());
        }
        return "";
    }

    private String extractIntro(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        
        String[] lines = text.split("\n");
        StringBuilder intro = new StringBuilder();
        boolean foundIntro = false;
        int introLineCount = 0;
        int maxIntroLines = 10;
        
        for (String line : lines) {
            String trimmed = line.trim();
            
            if (!foundIntro) {
                if (isIntroStart(trimmed)) {
                    foundIntro = true;
                } else if (trimmed.length() > 50 && !isLikelyTitle(trimmed)) {
                    foundIntro = true;
                }
            }
            
            if (foundIntro) {
                if (isNewChapter(trimmed) && intro.length() > 100) {
                    break;
                }
                if (trimmed.length() > 0 && !isPageNumber(trimmed) && !isFooter(trimmed)) {
                    intro.append(trimmed).append(" ");
                    introLineCount++;
                    if (introLineCount >= maxIntroLines) {
                        break;
                    }
                }
            }
        }
        
        String result = intro.toString().trim();
        if (result.length() > 50) {
            System.out.println("[PdfTextExtractor] Extracted intro: " + result.length() + " chars");
            return truncateText(result);
        }
        
        return null;
    }

    private boolean isIntroStart(String line) {
        if (line == null || line.length() > 100) {
            return false;
        }
        
        String lower = line.toLowerCase();
        String[] introKeywords = {
            "摘要", "概述", "简介", "关于本文", "本文主要", "本文旨在",
            "abstract", "summary", "introduction", "preface", "foreword"
        };
        
        for (String keyword : introKeywords) {
            if (lower.startsWith(keyword.toLowerCase())) {
                return true;
            }
        }
        
        for (String pattern : INTRO_PATTERNS) {
            if (Pattern.compile(pattern, Pattern.CASE_INSENSITIVE).matcher(line).find()) {
                return true;
            }
        }
        
        return false;
    }

    private boolean isNewChapter(String line) {
        if (line == null || line.length() > 100) {
            return false;
        }
        
        String[] chapterKeywords = {
            "第", "章", "chapter", "section", "小结", "参考文献", "附录"
        };
        
        String lower = line.toLowerCase();
        int count = 0;
        for (String keyword : chapterKeywords) {
            if (lower.contains(keyword.toLowerCase())) {
                count++;
            }
        }
        return count >= 2;
    }

    private boolean isLikelyTitle(String line) {
        if (line == null || line.length() > 100) {
            return false;
        }
        return line.length() < 80 && !line.contains("。") && !line.contains(",");
    }

    private boolean isPageNumber(String line) {
        if (line == null || line.length() > 10) {
            return false;
        }
        return line.matches("^\\s*\\d+\\s*$") || line.matches("^[-—]?\\s*\\d+\\s*[-—]?$");
    }

    private boolean isFooter(String line) {
        if (line == null || line.length() > 50) {
            return false;
        }
        String[] footerKeywords = {"页", "第", "共", "page"};
        for (String keyword : footerKeywords) {
            if (line.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private String truncateText(String text) {
        if (text == null || text.length() <= MAX_CHARS) {
            return text;
        }
        return text.substring(0, MAX_CHARS) + "...";
    }

    private String cleanText(String text) {
        if (text == null) return "";
        text = text.replaceAll("\\s{3,}", "\n\n");
        text = text.replaceAll("[ \t]+", " ");
        text = text.replaceAll("(?m)^[ \t]+|[ \t]+$", "");
        return text.trim();
    }
}
