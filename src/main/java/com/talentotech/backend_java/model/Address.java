package com.talentotech.backend_java.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Dirección reutilizable por órdenes y envíos.
 */
@Embeddable
public class Address {

    @Column(name = "recipient_name", length = 255)
    private String recipientName;

    @Column(name = "street", length = 255)
    private String street;

    @Column(name = "city", length = 255)
    private String city;

    @Column(name = "state", length = 255)
    private String state;

    @Column(name = "postal_code", length = 20)
    private String postalCode;

    @Column(name = "country", length = 100)
    private String country;

    @Column(name = "phone", length = 50)
    private String phone;

    protected Address() {
    }

    public Address(String recipientName, String street, String city, String state, String postalCode,
            String country, String phone) {
        this.recipientName = recipientName;
        this.street = street;
        this.city = city;
        this.state = state;
        this.postalCode = postalCode;
        this.country = country;
        this.phone = phone;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public String getStreet() {
        return street;
    }

    public String getCity() {
        return city;
    }

    public String getState() {
        return state;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public String getCountry() {
        return country;
    }

    public String getPhone() {
        return phone;
    }
}
