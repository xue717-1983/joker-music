package cn.edu.seig.jokermusic.enumeration;

/** Email verification code workflows supported by the account service. */
public enum EmailCodePurpose {
    REGISTER("register", "注册账号"),
    RESET_PASSWORD("reset-password", "重置密码");

    private final String key;
    private final String description;

    EmailCodePurpose(String key, String description) {
        this.key = key;
        this.description = description;
    }

    public String getKey() {
        return key;
    }

    public String getDescription() {
        return description;
    }
}
