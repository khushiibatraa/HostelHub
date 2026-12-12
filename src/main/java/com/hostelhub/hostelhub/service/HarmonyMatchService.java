package com.hostelhub.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Compares lifestyle preferences with a small, rule-based scoring system. */
public final class HarmonyMatchService {

    public record Preferences(
            String sleep,
            String study,
            String wake,
            String cleanliness,
            String noise) {
    }

    public record Report(List<Integer> parameterScores, double score, String category) {
    }

    private static final int[] WEIGHTS = {25, 20, 15, 15, 10};

    // The order represents increasing preference intensity. Adjacent choices
    // receive partial credit; choices at opposite ends receive no credit.
    private static final List<List<String>> PREFERENCE_ORDER = List.of(
            List.of("early sleeper", "moderate", "night owl"),
            List.of("silent study", "occasional group study", "frequent group study"),
            List.of("early", "moderate", "late"),
            List.of("very clean", "moderately clean", "relaxed"),
            List.of("silence", "low noise", "comfortable with noise"));

    public Report compare(Preferences firstStudent, Preferences secondStudent) {
        List<String> firstAnswers = answers(firstStudent);
        List<String> secondAnswers = answers(secondStudent);
        List<Integer> parameterScores = new ArrayList<>();

        int weightedScore = 0;
        int weightUsed = 0;

        for (int i = 0; i < PREFERENCE_ORDER.size(); i++) {
            int score = compareOnePreference(
                    firstAnswers.get(i), secondAnswers.get(i), PREFERENCE_ORDER.get(i));
            parameterScores.add(score);

            // An unrecognised or missing answer is not included in the total.
            if (isValidAnswer(firstAnswers.get(i), PREFERENCE_ORDER.get(i))
                    && isValidAnswer(secondAnswers.get(i), PREFERENCE_ORDER.get(i))) {
                weightedScore += score * WEIGHTS[i];
                weightUsed += WEIGHTS[i];
            }
        }

        double finalScore = weightUsed == 0
                ? 0
                : (double) weightedScore / weightUsed;

        return new Report(
                List.copyOf(parameterScores),
                finalScore,
                categoryFor(finalScore));
    }

    private List<String> answers(Preferences preferences) {
        return Arrays.asList(
                preferences.sleep(),
                preferences.study(),
                preferences.wake(),
                preferences.cleanliness(),
                preferences.noise());
    }

    private int compareOnePreference(String first, String second, List<String> choices) {
        if (!isValidAnswer(first, choices) || !isValidAnswer(second, choices)) {
            return 0;
        }

        int firstPosition = choices.indexOf(first.toLowerCase());
        int secondPosition = choices.indexOf(second.toLowerCase());
        int difference = Math.abs(firstPosition - secondPosition);

        if (difference == 0) {
            return 100;
        }
        if (difference == 1) {
            return 50;
        }
        return 0;
    }

    private boolean isValidAnswer(String answer, List<String> choices) {
        return answer != null && choices.contains(answer.toLowerCase());
    }

    private String categoryFor(double score) {
        if (score >= 80) {
            return "Highly Compatible";
        }
        if (score >= 60) {
            return "Moderate";
        }
        return "Low";
    }
}
