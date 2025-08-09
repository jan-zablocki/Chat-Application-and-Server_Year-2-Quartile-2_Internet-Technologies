import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;

public class Main {
    private final static int TIMEOUT = 2500;

    public final static String SERVER_IP = " itech-app.agreeableforest-7d80e3cc.westeurope.azurecontainerapps.io";
    public final static int SERVER_PORT = 1337;


    public static void main(String[] args) {
        new Main().connectToServer();
    }

    private void connectToServer(){
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(SERVER_IP, SERVER_PORT), TIMEOUT);

            InputStream inputStream = socket.getInputStream();
            OutputStream outputStream = socket.getOutputStream();

            try {
                //Prepare to receive data
                BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));

                readNewChalange(reader);

                //Answer to first task: convert provided bytes into a bytes array and flush it in the stream
                byte[] bytes = {(byte) 0x50, (byte) 0x39, (byte) 0xa1};
                outputStream.write(bytes);
                outputStream.flush();

                //Receive second task
                readNewChalange(reader);

                //Convert the digits into a string, so the string can be converted into UTF8 characters
                byte[] utf8 = Integer.toString(541468).getBytes(StandardCharsets.UTF_8);
                outputStream.write(utf8);
                outputStream.flush();

                //Receive next task
                readNewChalange(reader);

                //Convert octal byte to bytes by adding 0 to beginning of them
                byte[] bytesTwo = {(byte) 0103, (byte) 0247, (byte) 0231};
                outputStream.write(bytesTwo);
                outputStream.flush();

                //Save the output of this challenge
                String output = readNewChalange(reader);

                //Get the last 44 characters of it and convert it into base64
                byte[] base64Byte = Base64.getDecoder().decode(output.substring(output.length() - 44));
                outputStream.write(base64Byte);
                outputStream.flush();

                //Obtain input for AES-128 challange
                output = readNewChalange(reader);

                //Decrypt AES-128 in ECB mode
                byte[] aesAnswer = solveAESChallenge(output);
                outputStream.write(aesAnswer);
                outputStream.flush();

                //Obtain input for the RSA challenge
                String rsaInput = loadChosenAmountOfLines(reader, 30);

                byte[] rsaAnswer = solveRSAChallenge(rsaInput);
                outputStream.write(rsaAnswer);
                outputStream.flush();

                readNewChalange(reader);

                System.out.println("\nAnswer 1:");
                System.out.println(Arrays.toString(bytes));
                System.out.println(new String(bytes, StandardCharsets.UTF_8));
                System.out.println("\nAnswer 2:");
                System.out.println(Arrays.toString(utf8));
                System.out.println(new String(utf8, StandardCharsets.UTF_8));
                System.out.println("\nAnswer 3:");
                System.out.println(Arrays.toString(bytesTwo));
                System.out.println(new String(bytesTwo, StandardCharsets.UTF_8));
                System.out.println("\nAnswer 4:");
                System.out.println(Arrays.toString(base64Byte));
                System.out.println(new String(base64Byte, StandardCharsets.UTF_8));
                System.out.println("\nAnswer 5:");
                System.out.println(Arrays.toString(aesAnswer));
                System.out.println(new String(aesAnswer, StandardCharsets.UTF_8));
                System.out.println("\nAnswer 6:");
                System.out.println(Arrays.toString(rsaAnswer));
                System.out.println(new String(rsaAnswer, StandardCharsets.UTF_8));

            } catch (IOException e) {
                throw new RuntimeException(e);
            }


        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private String readNewChalange(BufferedReader reader) throws IOException {
        //Receive next task
        String line = reader.readLine();
        System.out.println(line + "\n");
        return line;
    }

    private String loadChosenAmountOfLines(BufferedReader reader, int lines ) throws IOException {
        StringBuilder stringBuilder = new StringBuilder();

        for(int i = 0; i < lines; i++) {
            String line =reader.readLine();
            stringBuilder.append(line);
            System.out.println(line);
        }
        return stringBuilder.toString();
    }

    private byte[] solveAESChallenge(String output){
        try {
            //Get keys from string
            String key = output.substring(701, 725);
            String encrypted = output.substring(826, 934);

            //Decode base64 into bytes
            byte[] decodedKey = Base64.getDecoder().decode(key);
            byte[] decodedMessage = Base64.getDecoder().decode(encrypted);

            //Prepare message to be decrypted
            SecretKeySpec keySpec = new SecretKeySpec(decodedKey, "AES");
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");

            cipher.init(Cipher.DECRYPT_MODE, keySpec);

            //Decrypt bytes and return data
            return cipher.doFinal(decodedMessage);

        } catch (NoSuchAlgorithmException | NoSuchPaddingException | IllegalBlockSizeException | BadPaddingException |
                 InvalidKeyException e) {
            throw new RuntimeException(e);
        }

    }

    private byte[] solveRSAChallenge(String output){
        try {
            //Get keys from string
            String key = output.substring(431, 2055);
            String encrypted = output.substring(2222, 2566);

            //Decode base64 into bytes
            byte[] decodedKey = Base64.getDecoder().decode(key);
            byte[] decodedMessage = Base64.getDecoder().decode(encrypted);

            //There lines of code below make the difference between the RSA and AES encryption
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(decodedKey);
            PrivateKey privateKey = keyFactory.generatePrivate(keySpec);

            //AES/ECB/PKCS5Padding was changed to RSA/ECB/PKCS1Padding
            Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
            cipher.init(Cipher.DECRYPT_MODE, privateKey);

            //Decrypt bytes and return data
            return cipher.doFinal(decodedMessage);


        } catch (NoSuchAlgorithmException | NoSuchPaddingException | IllegalBlockSizeException | BadPaddingException |
                 InvalidKeyException | InvalidKeySpecException e) {
            throw new RuntimeException(e);
        }
    }
}