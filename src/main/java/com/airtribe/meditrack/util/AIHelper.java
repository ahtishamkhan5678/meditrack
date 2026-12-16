package com.airtribe.meditrack.util;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Specialization;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Rule-based assistant: suggests a specialization and doctors from symptoms, and free
 * appointment slots. It only matches keywords; it is not medical advice.
 */
public final class AIHelper {

    /** How far ahead to look for free slots. */
    private static final int MAX_DAYS_AHEAD = 30;

    private static final Map<Specialization, List<Pattern>> RULES;

    static {
        Map<Specialization, List<Pattern>> rules = new EnumMap<>(Specialization.class);
        addRule(rules, Specialization.GENERAL_PHYSICIAN, "fever", "cold", "cough", "fatigue", "weakness", "vomiting");
        addRule(rules, Specialization.CARDIOLOGIST, "chest pain", "heart", "palpitation", "breathless", "blood pressure");
        addRule(rules, Specialization.DERMATOLOGIST, "skin", "rash", "acne", "itching", "eczema", "hair loss");
        addRule(rules, Specialization.PEDIATRICIAN, "child", "children", "baby", "babies", "infant", "toddler", "vaccination");
        addRule(rules, Specialization.ORTHOPEDIC, "bone", "joint", "fracture", "back pain", "knee", "sprain");
        addRule(rules, Specialization.NEUROLOGIST, "headache", "migraine", "seizure", "numbness", "dizziness", "memory loss");
        addRule(rules, Specialization.ENT, "ear", "nose", "throat", "sinus", "hearing", "tonsil");
        addRule(rules, Specialization.GYNECOLOGIST, "pregnancy", "pregnant", "menstrual", "period pain");
        RULES = Collections.unmodifiableMap(rules);
    }

    private AIHelper() {
        // utility class: no instances
    }

    /** Matches whole words (optionally plural), so "ear" is not found inside "heart". */
    private static void addRule(Map<Specialization, List<Pattern>> rules,
                                Specialization specialization, String... keywords) {
        List<Pattern> patterns = new ArrayList<>();
        for (String keyword : keywords) {
            patterns.add(Pattern.compile("\\b" + keyword + "(?:e?s)?\\b", Pattern.CASE_INSENSITIVE));
        }
        rules.put(specialization, patterns);
    }

    /**
     * The specialization whose keywords match the most. A specialist wins a tie against a
     * general physician, who is also the answer when nothing matches.
     */
    public static Specialization recommendSpecialization(String symptoms) {
        String text = Validator.requireNonBlank(symptoms, "Symptoms");
        Specialization best = Specialization.GENERAL_PHYSICIAN;
        long bestScore = 0;
        for (Map.Entry<Specialization, List<Pattern>> rule : RULES.entrySet()) {
            long score = rule.getValue().stream().filter(p -> p.matcher(text).find()).count();
            boolean specialistTie = score > 0 && score == bestScore && best == Specialization.GENERAL_PHYSICIAN;
            if (score > bestScore || specialistTie) {
                best = rule.getKey();
                bestScore = score;
            }
        }
        return best;
    }

    /**
     * Doctors for the symptoms, cheapest first. Falls back to general physicians when the
     * clinic has no doctor of the recommended specialization.
     */
    public static List<Doctor> recommendDoctors(String symptoms, Collection<Doctor> doctors) {
        List<Doctor> matches = withSpecialization(doctors, recommendSpecialization(symptoms));
        return matches.isEmpty()
                ? withSpecialization(doctors, Specialization.GENERAL_PHYSICIAN)
                : matches;
    }

    private static List<Doctor> withSpecialization(Collection<Doctor> doctors, Specialization specialization) {
        return doctors.stream()
                .filter(d -> d.getSpecialization() == specialization)
                .sorted(Doctor.BY_FEE)
                .collect(Collectors.toList());
    }

    /**
     * The doctor's next free slots after {@code after}, within clinic hours, Monday to Saturday.
     *
     * @return up to {@code count} start times; fewer if the next 30 days are nearly full
     */
    public static List<LocalDateTime> suggestSlots(Doctor doctor, Collection<Appointment> appointments,
                                                   LocalDateTime after, int count) {
        List<Appointment> booked = appointments.stream()
                .filter(a -> a.isActive() && a.getDoctor().equals(doctor))
                .collect(Collectors.toList());
        LocalTime closing = LocalTime.of(Constants.CLOSING_HOUR, 0);
        List<LocalDateTime> slots = new ArrayList<>();

        for (int day = 0; day <= MAX_DAYS_AHEAD; day++) {
            LocalDateTime slot = after.toLocalDate().plusDays(day).atTime(Constants.OPENING_HOUR, 0);
            if (slot.getDayOfWeek() == DayOfWeek.SUNDAY) {
                continue;
            }
            LocalDateTime endOfDay = slot.with(closing);
            while (!slot.plusMinutes(Constants.SLOT_MINUTES).isAfter(endOfDay)) {
                if (slots.size() >= count) {
                    return slots;
                }
                LocalDateTime candidate = slot;
                if (candidate.isAfter(after) && booked.stream().noneMatch(a -> a.overlaps(candidate))) {
                    slots.add(candidate);
                }
                slot = slot.plusMinutes(Constants.SLOT_MINUTES);
            }
        }
        return slots;
    }
}
