package protocoltests;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import protocoltests.protocol.messages.*;
import protocoltests.protocol.utils.Utils;

import java.io.*;
import java.net.Socket;
import java.util.Properties;
import java.util.Random;

import static java.time.Duration.ofMillis;
import static org.junit.jupiter.api.Assertions.*;

public class PrivateMessageTests {
    private final static Properties PROPS = new Properties();

    private Socket socketUser1, socketUser2, socketUser3;
    private BufferedReader inUser1, inUser2, inUser3;
    private PrintWriter outUser1, outUser2, outUser3;

    private final static int MAX_DELTA_ALLOWED_MS = 100;

    @BeforeAll
    static void setupAll() throws IOException {
        InputStream in = MultipleUserTests.class.getResourceAsStream("testconfig.properties");
        PROPS.load(in);
        in.close();
    }

    @BeforeEach
    void setup() throws IOException {
        socketUser1 = new Socket(PROPS.getProperty("host"), Integer.parseInt(PROPS.getProperty("port")));
        inUser1 = new BufferedReader(new InputStreamReader(socketUser1.getInputStream()));
        outUser1 = new PrintWriter(socketUser1.getOutputStream(), true);

        socketUser2 = new Socket(PROPS.getProperty("host"), Integer.parseInt(PROPS.getProperty("port")));
        inUser2 = new BufferedReader(new InputStreamReader(socketUser2.getInputStream()));
        outUser2 = new PrintWriter(socketUser2.getOutputStream(), true);

        socketUser3 = new Socket(PROPS.getProperty("host"), Integer.parseInt(PROPS.getProperty("port")));
        inUser3 = new BufferedReader(new InputStreamReader(socketUser3.getInputStream()));
        outUser3 = new PrintWriter(socketUser3.getOutputStream(), true);
    }

    @AfterEach
    void cleanup() throws IOException {
        socketUser1.close();
        socketUser2.close();
        socketUser3.close();
    }

    //GOOD WEATHER
    //Send a normal private message to a user (random name)
    @Test
    void tc61PrivateMessageSendsCorrectlyToAnotherUser() throws JsonProcessingException {
        String user1Name = generateRandomString();
        String user2Name = generateRandomString();
        String user3Name = generateRandomString();
        String message = "Secret message to " + user2Name;

        //Ready msg
        receiveLineWithTimeout(inUser1);
        receiveLineWithTimeout(inUser2);
        receiveLineWithTimeout(inUser3);

        // Connect user1
        outUser1.println(Utils.objectToMessage(new Enter(user1Name)));
        outUser1.flush();
        receiveLineWithTimeout(inUser1);

        // Connect user2
        outUser2.println(Utils.objectToMessage(new Enter(user2Name)));
        outUser2.flush();
        receiveLineWithTimeout(inUser2);
        receiveLineWithTimeout(inUser1); //Receive the join message for user 2

        // Connect user3
        outUser3.println(Utils.objectToMessage(new Enter(user3Name)));
        outUser3.flush();
        receiveLineWithTimeout(inUser3);
        receiveLineWithTimeout(inUser2); //Receive the join message for user 3
        receiveLineWithTimeout(inUser1); //Receive the join message for user 3

        //Send private message to from user 1 to user 2
        outUser1.println(Utils.objectToMessage(new Private(user2Name, message)));
        outUser1.flush();

        //Receive and validate that user 2 got a message from user 1
        String resPrivate = receiveLineWithTimeout(inUser2);
        Private privateMess = Utils.messageToObject(resPrivate);
        assertEquals(new Private(user1Name,message), privateMess);

        //Make user 3 wait for response and let it timeout to show that nothing is sent. Thus proving that messages are private
        assertThrows(org.opentest4j.AssertionFailedError.class, () -> receiveLineWithTimeout(inUser3));
    }

    //BAD WEATHER
    //When logged in, send a message to non-existing user, an error is returned
    @Test
    void tc62SendingMessageToNonExistingUserReturnsError() throws IOException {
        String user1Name = generateRandomString();

        //Ready Message
        receiveLineWithTimeout(inUser1);

        //Logging in
        outUser1.println(Utils.objectToMessage(new Enter(user1Name)));
        outUser1.flush();
        receiveLineWithTimeout(inUser1);

        //Sending message to a non existing user
        outUser1.println(Utils.objectToMessage(new Private("nonExistingUser", "Some message that will be lost to ether")));
        outUser1.flush();

        //Expect an error message code 6001
        String resPrivate = receiveLineWithTimeout(inUser1);
        PrivateResp privateResp = Utils.messageToObject(resPrivate);
        assertEquals(new PrivateResp("ERROR", 6001), privateResp);
    }

    //When not being logged in, request to send a message
    @Test
    void tc63WhenUserIsNotLoggedInPrivateMessageRequestWillReturnError() throws IOException {
        String user1Name = generateRandomString();
        String user2Name = generateRandomString();
        String message = "Secret message from " + user2Name;

        //Ready msg
        receiveLineWithTimeout(inUser1);
        receiveLineWithTimeout(inUser2);

        // Connect user1
        outUser1.println(Utils.objectToMessage(new Enter(user1Name)));
        outUser1.flush();
        receiveLineWithTimeout(inUser1);

        //Send private message to from user 1 to user 2 without logging in
        outUser2.println(Utils.objectToMessage(new Private(user2Name, message)));
        outUser2.flush();

        //Receive and validate that user 2 got a message from user 1
        String resPrivate = receiveLineWithTimeout(inUser2);
        PrivateResp privateResp = Utils.messageToObject(resPrivate);
        assertEquals(new PrivateResp("ERROR", 6000), privateResp);

        //Assert that the other user does not get anny message about it.
        assertThrows(org.opentest4j.AssertionFailedError.class, () -> receiveLineWithTimeout(inUser1));
    }


    //ODD CASES

    //Send invalid json
    @Test
    void tc64SendingPrivateMessagesWithInvalidJsonReturnsParseError() throws IOException {
        String user1Name = generateRandomString();
        String user2Name = generateRandomString();
        String invalidInput = "PRIVATE_REQ {\\}";

        //Ready msg
        receiveLineWithTimeout(inUser1);
        receiveLineWithTimeout(inUser2);

        // Connect user1
        outUser1.println(Utils.objectToMessage(new Enter(user1Name)));
        outUser1.flush();
        receiveLineWithTimeout(inUser1);

        // Connect user2
        outUser2.println(Utils.objectToMessage(new Enter(user2Name)));
        outUser2.flush();
        receiveLineWithTimeout(inUser1);

        // Send invalid JSON
        outUser1.println(invalidInput);
        outUser1.flush();

        //Receive and validate that user 2 got a message from user 1
        String resPrivate = receiveLineWithTimeout(inUser1);
        ParseError parseError = Utils.messageToObject(resPrivate);
        assertEquals(new ParseError(), parseError);
    }

    private String receiveLineWithTimeout(BufferedReader reader) {
        return assertTimeoutPreemptively(ofMillis(MAX_DELTA_ALLOWED_MS), reader::readLine);
    }

    //Generated using ChatGPT
    private String generateRandomString() {
        Random random = new Random();
        int length = random.nextInt(8) + 5; // Random length between 5 and 12
        StringBuilder sb = new StringBuilder(length);
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

        for (int i = 0; i < length; i++) {
            sb.append(alphabet.charAt(random.nextInt(alphabet.length())));
        }

        return sb.toString();
    }



}
