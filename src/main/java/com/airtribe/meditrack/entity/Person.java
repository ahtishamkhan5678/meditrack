package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.util.Validator;

/**
 * Common base for Doctor and Patient (inheritance: Person -> Doctor, Patient).
 * Fields are private (encapsulation); every write goes through
 * {@link Validator}, so an invalid Person can never exist.
 */
public abstract class Person extends MedicalEntity {

    private static final long serialVersionUID = 1L;

    private String name;
    private int age;
    private String phone;

    protected Person(String id, String name, int age, String phone) {
        super(id);
        // Reuse the setters so construction and updates share the same validation.
        setName(name);
        setAge(age);
        setPhone(phone);
    }

    public String getName() {
        return name;
    }

    public final void setName(String name) {
        this.name = Validator.validateName(name);
    }

    public int getAge() {
        return age;
    }

    public final void setAge(int age) {
        this.age = Validator.validateAge(age);
    }

    public String getPhone() {
        return phone;
    }

    public final void setPhone(String phone) {
        this.phone = Validator.validatePhone(phone);
    }
}
