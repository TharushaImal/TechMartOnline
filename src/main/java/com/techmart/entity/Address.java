package com.techmart.entity;

import jakarta.persistence.*;

import java.io.Serializable;

@Entity
@Table(name = "addresses")
@NamedQueries({
        @NamedQuery(
                name  = "Address.findByUser",
                query = "SELECT a FROM Address a WHERE a.user.id = :userId"
        ),
        @NamedQuery(
                name  = "Address.findDefaultByUser",
                query = "SELECT a FROM Address a WHERE a.user.id = :userId AND a.isDefault = true"
        )
})
public class Address implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "users_id", referencedColumnName = "id", nullable = false)
    private User user;

    @Column(name = "lane", nullable = false, length = 260)
    private String lane;

    @Column(name = "city", nullable = false, length = 100)
    private String city;

    @Column(name = "province", length = 100)
    private String province;

    @Column(name = "postal_code", length = 20)
    private String postalCode;

    @Column(name = "country", nullable = false, length = 100)
    private String country;

    @Column(name = "`default`")
    private boolean isDefault = false;

    public Address() {
    }

    public Address(Long id, User user, String lane, String city, String province, String postalCode, String country, boolean isDefault) {
        this.id = id;
        this.user = user;
        this.lane = lane;
        this.city = city;
        this.province = province;
        this.postalCode = postalCode;
        this.country = country;
        this.isDefault = isDefault;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getLane() {
        return lane;
    }

    public void setLane(String lane) {
        this.lane = lane;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getProvince() {
        return province;
    }

    public void setProvince(String province) {
        this.province = province;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public boolean isDefault() {
        return isDefault;
    }

    public void setDefault(boolean aDefault) {
        isDefault = aDefault;
    }

    @Override
    public String toString() {
        return "Address{id=" + id + ", city='" + city + "', country='" + country + "'}";
    }
}
