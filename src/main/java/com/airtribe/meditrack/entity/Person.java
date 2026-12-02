package com.airtribe.meditrack.entity;

/**
 * Common base for Doctor and Patient (inheritance: Person -> Doctor, Patient).
 * Phase 0 shared contract.
 */
public abstract class Person extends MedicalEntity {

    private String name;
    private int age;
    private String phone;

    protected Person(String id, String name, int age, String phone) {
        super(id);
        // TODO(Module A): route through Validator once it exists (centralized validation).
        this.name = name;
        this.age = age;
        this.phone = phone;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
