package com.app.facturation.model;

import org.springframework.web.multipart.MultipartFile;

public class RegisterDto {
    private String phoneNumber;
    private String password;
    private String storeName;
    private String storeAddress;
    private String storePhone;
    private String storeNinea;
    private String storeDescription;
    private MultipartFile logo;

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getStoreName() { return storeName; }
    public void setStoreName(String storeName) { this.storeName = storeName; }
    public String getStoreAddress() { return storeAddress; }
    public void setStoreAddress(String storeAddress) { this.storeAddress = storeAddress; }
    public String getStorePhone() { return storePhone; }
    public void setStorePhone(String storePhone) { this.storePhone = storePhone; }
    public String getStoreNinea() { return storeNinea; }
    public void setStoreNinea(String storeNinea) { this.storeNinea = storeNinea; }
    public String getStoreDescription() { return storeDescription; }
    public void setStoreDescription(String storeDescription) { this.storeDescription = storeDescription; }
    public MultipartFile getLogo() { return logo; }
    public void setLogo(MultipartFile logo) { this.logo = logo; }
}
