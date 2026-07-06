package com.techmart.web.jsf;

import com.techmart.ejb.AuthServiceBean;
import com.techmart.ejb.ShoppingCartBean;
import com.techmart.ejb.UserServiceBean;
import com.techmart.entity.User;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;

import java.io.Serializable;
import java.util.logging.Logger;

@Named("loginController")
@SessionScoped
public class LoginController implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(LoginController.class.getName());

    @EJB
    private UserServiceBean userService;

    @jakarta.inject.Inject
    private CartController cartController;

    private User loggedInUser;
    private boolean loggedIn = false;

    private String username;
    private String password;

    private String regUsername;
    private String regEmail;
    private String regPassword;
    private String regConfirmPassword;
    private String regFname;
    private String regLname;
    private String regMobile;

    @PostConstruct
    public void init() {
        loggedIn = false;
        loggedInUser = null;
    }


    public String login() {
        try {
            if (username == null || username.isBlank() || password == null || password.isBlank()) {
                addError("Username and password are required.");
                return null;
            }
            User user = userService.authenticate(username, password);

            if (user == null) {
                addError("Invalid username or password. Please try again.");
                LOGGER.warning("Failed login attempt for username: " + username);
                return null;
            }

            this.loggedInUser = user;
            this.loggedIn = true;
            cartController.initCart(user.getId());

            LOGGER.info("User logged in successfully: " + username);
            return "/index?faces-redirect=true";

        } catch (Exception e) {
            LOGGER.severe("Login error: " + e.getMessage());
            addError("A system error occurred. Please try again.");
            return null;
        } finally {
            this.password = null;
        }
    }


    public String logout() {
        LOGGER.info("User logging out: " + (loggedInUser != null ? loggedInUser.getUsername() : "unknown"));
        FacesContext.getCurrentInstance().getExternalContext().invalidateSession();
        return "/pages/login?faces-redirect=true";
    }

    public String register() {
        try {
            if (regUsername == null || regUsername.isBlank()) {
                addError("Username is required.");
                return null;
            }
            if (regEmail == null || regEmail.isBlank()) {
                addError("Email is required.");
                return null;
            }
            if (regPassword == null || regPassword.length() < 6) {
                addError("Password must be at least 6 characters.");
                return null;
            }
            if (!regPassword.equals(regConfirmPassword)) {
                addError("Passwords do not match.");
                return null;
            }
            if (regFname == null || regFname.isBlank() || regLname == null || regLname.isBlank()) {
                addError("First name and last name are required.");
                return null;
            }

            User newUser = userService.registerUser(regUsername, regEmail, regPassword, regFname, regLname);

            this.loggedInUser = newUser;
            this.loggedIn = true;
            cartController.initCart(newUser.getId());
            LOGGER.info("New user registered and logged in: " + regUsername);
            clearRegistrationForm();
            return "/index?faces-redirect=true";

        } catch (IllegalArgumentException e) {
            addError(e.getMessage());
            return null;
        } catch (Exception e) {
            LOGGER.severe("Registration error: " + e.getMessage());
            addError("Registration failed. Please try again.");
            return null;
        }
    }

    public String requireLogin() {
        if (!loggedIn) {
            return "/pages/login?faces-redirect=true";
        }
        return null;
    }


    public boolean isAdmin() {
        if (loggedIn && loggedInUser != null && loggedInUser.getRole() == User.Role.Admin) {
            return true;
        } else {
            return false;
        }
    }

    public String getDisplayName() {
        if (loggedInUser == null) return "Guest";
        return loggedInUser.getFname() + " " + loggedInUser.getLname();
    }


    private void addError(String message) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_ERROR, message, null));
    }


    private void clearRegistrationForm() {
        regUsername = null;
        regEmail = null;
        regPassword = null;
        regConfirmPassword = null;
        regFname = null;
        regLname = null;
        regMobile = null;
    }


    public User getLoggedInUser() {
        return loggedInUser;
    }

    public void setLoggedInUser(User loggedInUser) {
        this.loggedInUser = loggedInUser;
    }

    public boolean isLoggedIn() {
        return loggedIn;
    }

    public void setLoggedIn(boolean loggedIn) {
        this.loggedIn = loggedIn;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRegUsername() {
        return regUsername;
    }

    public void setRegUsername(String regUsername) {
        this.regUsername = regUsername;
    }

    public String getRegEmail() {
        return regEmail;
    }

    public void setRegEmail(String regEmail) {
        this.regEmail = regEmail;
    }

    public String getRegPassword() {
        return regPassword;
    }

    public void setRegPassword(String regPassword) {
        this.regPassword = regPassword;
    }

    public String getRegConfirmPassword() {
        return regConfirmPassword;
    }

    public void setRegConfirmPassword(String regConfirmPassword) {
        this.regConfirmPassword = regConfirmPassword;
    }

    public String getRegFname() {
        return regFname;
    }

    public void setRegFname(String regFname) {
        this.regFname = regFname;
    }

    public String getRegLname() {
        return regLname;
    }

    public void setRegLname(String regLname) {
        this.regLname = regLname;
    }

    public String getRegMobile() {
        return regMobile;
    }

    public void setRegMobile(String regMobile) {
        this.regMobile = regMobile;
    }
}
