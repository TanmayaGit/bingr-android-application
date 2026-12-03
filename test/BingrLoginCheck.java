package app.bingr.wrapper;

public class BingrLoginCheck {
    public static void main(String[] args) {
        String login = "https://bingr.st/login?next=%2Fhome";
        if (!BingrLogin.providerStart(DomainResolver.PRIMARY, login, "https://api.bingr.st/api/auth/google?ref=bingr.st")
                || !BingrLogin.providerStart(DomainResolver.PRIMARY, login, "https://api.bingr.st/api/auth/github")
                || BingrLogin.providerStart(DomainResolver.PRIMARY, login, "https://api.bingr.st.evil.test/api/auth/google")
                || BingrLogin.providerStart(DomainResolver.PRIMARY, "https://bingr.st/home", "https://api.bingr.st/api/auth/google")
                || !BingrLogin.mirrorLogin(DomainResolver.PRIMARY, login, "https://bingr.one/home")
                || BingrLogin.mirrorLogin(DomainResolver.PRIMARY, login, "https://accounts.google.com/login")
                || !BingrLogin.approvalLink(DomainResolver.PRIMARY, "https://bingr.st/auth/pair?code=ABcd123-xyz")
                || BingrLogin.approvalLink(DomainResolver.PRIMARY, "https://bingr.one/auth/pair?code=ABcd123-xyz")
                || BingrLogin.approvalLink(DomainResolver.PRIMARY, "https://bingr.st/auth/pair?code=ABcd123-xyz&next=https://evil.test")
                || BingrLogin.approvalLink(DomainResolver.PRIMARY, "https://bingr.st/auth/other?code=ABcd123-xyz")) {
            throw new AssertionError("Sign-in URL check failed");
        }
        System.out.println("Passed sign-in routing and approval link validation.");
    }
}
