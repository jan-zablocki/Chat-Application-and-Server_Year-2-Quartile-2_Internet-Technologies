package protocoltests;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import protocoltests.protocol.messages.*;
import protocoltests.protocol.utils.Utils;

import java.io.*;
import java.net.Socket;
import java.util.List;
import java.util.Properties;

import static java.time.Duration.ofMillis;
import static org.junit.jupiter.api.Assertions.*;

public class ListUsersTests {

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
    //Send LIST when user is logged in, and so are others -> get the list of all users
    @Test
    void tc71ListOfUsersIsRetreivedNormally() throws IOException {
        String[] usernames = {"user1", "user2", "user3"};

        //Ready msg
        receiveLineWithTimeout(inUser1);
        receiveLineWithTimeout(inUser2);
        receiveLineWithTimeout(inUser3);

        // Connect user1
        outUser1.println(Utils.objectToMessage(new Enter(usernames[0])));
        outUser1.flush();
        receiveLineWithTimeout(inUser1);

        // Connect user2
        outUser2.println(Utils.objectToMessage(new Enter(usernames[1])));
        outUser2.flush();
        receiveLineWithTimeout(inUser2);
        receiveLineWithTimeout(inUser1); //Receive the join message for user 2

        // Connect user3
        outUser3.println(Utils.objectToMessage(new Enter(usernames[2])));
        outUser3.flush();
        receiveLineWithTimeout(inUser3);
        receiveLineWithTimeout(inUser2); //Receive the join message for user 3
        receiveLineWithTimeout(inUser1); //Receive the join message for user 3

        // Send out command to get a list of users
        outUser1.println(Utils.objectToMessage(new ListReq()));
        outUser1.flush();

        //Validate return message from server
        String listResponse = receiveLineWithTimeout(inUser1);
        ListUsers listOfUsers = Utils.messageToObject(listResponse);
        assertEquals(new ListUsers(List.of(usernames)), listOfUsers);

    }

    //Send LIST when user is logged in, but some are logging in -> get the list of all logged in users
    @Test
    void tc72ReturnedListOfUsersContainsOnlyLoggedInUsers() throws IOException {
        String[] usernames = {"user1", "user2", "user3"};
        String[] connectedUsers = {usernames[0], usernames[2]};

        //Ready msg
        receiveLineWithTimeout(inUser1);
        receiveLineWithTimeout(inUser3);

        // Connect user1
        outUser1.println(Utils.objectToMessage(new Enter(usernames[0])));
        outUser1.flush();
        receiveLineWithTimeout(inUser1);

        // Connect user3
        outUser3.println(Utils.objectToMessage(new Enter(usernames[2])));
        outUser3.flush();
        System.out.println(receiveLineWithTimeout(inUser3));
        receiveLineWithTimeout(inUser1); //Receive the join message for user 3

        // Send out command to get a list of users
        outUser1.println(Utils.objectToMessage(new ListReq()));
        outUser1.flush();

        //Validate return message from server
        String listResponse = receiveLineWithTimeout(inUser1);
        ListUsers listOfUsers = Utils.messageToObject(listResponse);
        assertEquals(new ListUsers(List.of(connectedUsers)), listOfUsers);
    }

    //BAD WEATHER
    //Send a LIST when user is not logged in -> get and error
    @Test
    void tc73NotLoggedInUserGetsNotLoggedInError() throws IOException {
        String user1Name = "user1";

        //Ready msg
        receiveLineWithTimeout(inUser1);
        receiveLineWithTimeout(inUser2);

        // Connect user1
        outUser1.println(Utils.objectToMessage(new Enter(user1Name)));
        outUser1.flush();
        receiveLineWithTimeout(inUser1);

        //Send private message to from user 1 to user 2 without logging in
        outUser2.println(Utils.objectToMessage(new ListReq()));
        outUser2.flush();

        //Validate that the response has given an error that the user is not logged in
        String stringResp = receiveLineWithTimeout(inUser2);
        ListResp listResp = Utils.messageToObject(stringResp);
        assertEquals(new ListResp("ERROR", 6000), listResp);
    }

    //Send LIST with a json string attached to the back while being logged in -> json is ignored and returns the list of users
    @Test
    void tc74ListRequestWithJsonWillIgnoreJson() throws IOException {
        String[] usernames = {"user1", "user2", "user3"};

        //Ready msg
        receiveLineWithTimeout(inUser1);
        receiveLineWithTimeout(inUser2);
        receiveLineWithTimeout(inUser3);

        // Connect user1
        outUser1.println(Utils.objectToMessage(new Enter(usernames[0])));
        outUser1.flush();
        receiveLineWithTimeout(inUser1);

        // Connect user2
        outUser2.println(Utils.objectToMessage(new Enter(usernames[1])));
        outUser2.flush();
        receiveLineWithTimeout(inUser2);
        receiveLineWithTimeout(inUser1); //Receive the join message for user 2

        // Connect user3
        outUser3.println(Utils.objectToMessage(new Enter(usernames[2])));
        outUser3.flush();
        receiveLineWithTimeout(inUser3);
        receiveLineWithTimeout(inUser2); //Receive the join message for user 3
        receiveLineWithTimeout(inUser1); //Receive the join message for user 3

        // Send out command to get a list of users with JSON
        outUser1.println(Utils.objectToMessage(new ListReq()) + " {\"username\": \"someUsername\"}");
        outUser1.flush();

        //Validate return message from server
        String listResponse = receiveLineWithTimeout(inUser1);
        ListUsers listOfUsers = Utils.messageToObject(listResponse);
        assertEquals(new ListUsers(List.of(usernames)), listOfUsers);
    }

    private String receiveLineWithTimeout(BufferedReader reader) {
        return assertTimeoutPreemptively(ofMillis(MAX_DELTA_ALLOWED_MS), reader::readLine);
    }

}
