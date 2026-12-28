/**Rough Draft 1, no changes have been made*/

package personal;
import java.sql.*;
import java.security.*;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Local authentication using salted PBKDF2-HMAC-SHA256 password hashes. */
public class Auth {

 private static final int ITERATIONS=210_000;

 private static final int KEY_BITS=256;

 private static String hash(String password)
 throws Exception{byte[] salt=new byte[16];

  SecureRandom.getInstanceStrong().nextBytes(salt);

  PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),salt,ITERATIONS,KEY_BITS);

  byte[] derived=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
  spec.clearPassword();

  return ITERATIONS+"$"+Base64.getEncoder().encodeToString(salt)+"$"+Base64.getEncoder().encodeToString(derived);
 }


 private static boolean verify(String password,String stored)
 throws Exception{
  String[] parts=stored.split("\\$");if(parts.length!=3)return false;

  int iterations=Integer.parseInt(parts[0]);byte[] salt=Base64.getDecoder().decode(parts[1]);
  byte[] expected=Base64.getDecoder().decode(parts[2]);

  PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),salt,iterations,expected.length*8);

  byte[] actual=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();spec.clearPassword();
  return MessageDigest.isEqual(expected,actual);

 }


 static long register(String username,String password)
 throws Exception{

  if(username==null||username.isBlank())
    throw new IllegalArgumentException("Username is required.");

  if(password.length()<8||password.length()>30||!password.matches(".*\\d.*")||!password.matches(".*[^A-Za-z0-9].*"))

   throw new IllegalArgumentException("Password must be 8-30 characters and include at least one number and one special character.");

  try(Connection c=Database.connect();
  PreparedStatement p=c.prepareStatement("INSERT INTO users(username,password_hash) VALUES(?,?)",Statement.RETURN_GENERATED_KEYS))
  
  {
   p.setString(1,username);
   p.setString(2,hash(password));
   p.executeUpdate();
   try(ResultSet r=p.getGeneratedKeys()){r.next();
    return r.getLong(1);}
  }
 }
 static long login(String username,String password)
 throws Exception{
  try(Connection c=Database.connect();
  PreparedStatement p=c.prepareStatement("SELECT id,password_hash FROM users WHERE username=?"))
  {
   p.setString(1,username);
   try(ResultSet r=p.executeQuery())
   {if(r.next()&&verify(password,r.getString(2)))return r.getLong(1);}

  }throw new IllegalArgumentException("Invalid username or password.");
 }
}
