package com.blooddonner.service;

import java.util.*;

/** Self-declaration questions for new donors. Common screening rules, NOT medical advice. */
public final class EligibilityRules {
    private EligibilityRules() {}

    public static final int MIN_WEIGHT_KG = 50;   // check this value with your teacher / local blood bank

    /** type: YESNO or NUMBER. For YESNO, an answer equal to blockIf stops the registration. */
    public record Question(String id, String text, String type, String blockIf, String reason, Integer min) {}

    public static final List<Question> QUESTIONS = List.of(
        new Question("weight", "আপনার ওজন কত কেজি?", "NUMBER", null,
                "রক্তদাতার ওজন কমপক্ষে " + MIN_WEIGHT_KG + " কেজি হতে হয়।", MIN_WEIGHT_KG),
        new Question("unwell", "গত ৭ দিনে কি আপনার জ্বর, সর্দি-কাশি, ডায়রিয়া বা অন্য কোনো অসুস্থতা হয়েছে?", "YESNO", "YES",
                "অসুস্থ অবস্থায় রক্ত দেওয়া যায় না। সম্পূর্ণ সুস্থ হয়ে আবার চেষ্টা করুন।", null),
        new Question("antibiotic", "আপনি কি এখন অ্যান্টিবায়োটিক খাচ্ছেন?", "YESNO", "YES",
                "অ্যান্টিবায়োটিকের কোর্স শেষ হওয়ার পর আবার চেষ্টা করুন।", null),
        new Question("surgery", "গত ৬ মাসে কি আপনার বড় অপারেশন হয়েছে বা আপনি নিজে রক্ত নিয়েছেন?", "YESNO", "YES",
                "অপারেশন বা রক্ত নেওয়ার পর কিছু মাস রক্ত দেওয়া যায় না।", null),
        new Question("tattoo", "গত ৬ মাসে কি ট্যাটু করিয়েছেন বা কান/নাক ছিদ্র করিয়েছেন?", "YESNO", "YES",
                "ট্যাটু বা ছিদ্র করার পর কয়েক মাস অপেক্ষা করতে হয়।", null),
        new Question("infection", "আপনার কি কখনো হেপাটাইটিস বি, হেপাটাইটিস সি বা এইচআইভি ধরা পড়েছে?", "YESNO", "YES",
                "এই ক্ষেত্রে অন্যের নিরাপত্তার জন্য রক্ত দেওয়া যায় না।", null),
        new Question("condition", "আপনার কি হৃদরোগ, খিঁচুনি (মৃগী), কিডনি বা লিভারের গুরুতর রোগ আছে?", "YESNO", "YES",
                "এই রোগ থাকলে রক্ত দেওয়া নিরাপদ নয়। ডাক্তারের পরামর্শ নিন।", null),
        new Question("pregnant", "আপনি কি এখন গর্ভবতী, বা শিশুকে বুকের দুধ খাওয়াচ্ছেন? (প্রযোজ্য না হলে 'না')", "YESNO", "YES",
                "গর্ভাবস্থা ও বুকের দুধ খাওয়ানোর সময় রক্ত দেওয়া যায় না।", null),
        new Question("alcohol", "গত ২৪ ঘণ্টায় কি মদ্যপান করেছেন?", "YESNO", "YES",
                "মদ্যপানের পর অন্তত ২৪ ঘণ্টা রক্ত দেওয়া যায় না।", null)
    );

    /** Throws a Bangla 400 error if an answer is missing or stops the donor. Answers are NOT stored. */
    public static void validate(Map<String, String> params) {
        List<String> problems = new ArrayList<>();
        for (Question q : QUESTIONS) {
            String v = params.get("q_" + q.id());
            if (v == null || v.isBlank()) throw new ApiException(400, "স্বাস্থ্য-সংক্রান্ত সব প্রশ্নের উত্তর দিন");
            if (q.type().equals("NUMBER")) {
                int kg;
                try { kg = Integer.parseInt(v.trim()); }
                catch (NumberFormatException e) { throw new ApiException(400, "ওজন সংখ্যায় দিন"); }
                if (kg < 30 || kg > 250) throw new ApiException(400, "ওজন ঠিক নয়");
                if (kg < q.min()) problems.add(q.reason());
            } else {
                if (!v.equals("YES") && !v.equals("NO")) throw new ApiException(400, "উত্তর ঠিক নয়");
                if (v.equals(q.blockIf())) problems.add(q.reason());
            }
        }
        if (!problems.isEmpty())
            throw new ApiException(400, "এখন আপনি রক্তদাতা হিসেবে নিবন্ধন করতে পারবেন না। " + String.join(" ", problems));
    }
}