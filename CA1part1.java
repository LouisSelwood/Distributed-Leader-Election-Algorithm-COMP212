import java.util.*;

class Node {
    //variables needed for lcr and hs
    int uniqueID;
    Node nextNode;
    Node prevNode;
    Integer incomingID = null;
    Integer sendID = null;
    Integer leaderID = null;
    Integer round = 1;
    String status = "unknown";
    Integer numOfMessages = 0;
    //variables needed just for hs
    Queue<Message> incomingClocks;
    Queue<Message> incomingCounterclocks;
    Queue<Message> sendClocks;
    Queue<Message> sendCounterclocks;
    Integer phase = 0;
    boolean reached = false;

    //initialises the node class
    public Node(int uniqueID){
        this.uniqueID = uniqueID;
        this.nextNode = null;
        this.prevNode = null;

        this.incomingClocks = new LinkedList<>();
        this.incomingCounterclocks = new LinkedList<>();
        this.sendClocks = new LinkedList<>();
        this.sendCounterclocks = new LinkedList<>();

    }
    public void sendMessageLCR(){
        if(sendID != null){
            nextNode.recieveMessageLCR(sendID);
        }
        sendID = null;
    }
    public void recieveMessageLCR (int message){
        numOfMessages ++;
        incomingID = message;
    }

    public void processMessagesLCR () {
        if(round == 1){
            sendID = uniqueID;
        }
        if(incomingID != null){
            if(incomingID > uniqueID){
                sendID = incomingID;
            }
            else if (incomingID == uniqueID){
                status = "leader";
            }
            incomingID = null;
        }
        round += 1;
    }

    //sends the outgoing messages from the last round
    public void sendMessageHS(){
        while (!sendClocks.isEmpty()){
            nextNode.recieveMessageCounterclockHS(sendClocks.poll());
        }
        while (!sendCounterclocks.isEmpty()){
            prevNode.recieveMessageClockHS(sendCounterclocks.poll());
        }
    }
    //recieves messages from its counterclockwise neighbor
    public void recieveMessageCounterclockHS (Message sendClock){
        numOfMessages ++;
        incomingCounterclocks.add(sendClock);
    }
    //recieves messages from its clockwise neighbor
    public void recieveMessageClockHS (Message sendCounterclock){
        numOfMessages ++;
        incomingClocks.add(sendCounterclock);
    }

    //processes the messages sent
    public void processMessagesHS () {
        //starts the leader election algorithm
        if(round == 1){
            sendClocks.add(new Message(uniqueID, "out", 1));
            sendCounterclocks.add(new Message(uniqueID, "out", 1));
        }
        //messages recieved from the counterclockwise neighbor
        while(!incomingCounterclocks.isEmpty()) {
            //save values from message and removes from queue
            Message incomingCounterclock = incomingCounterclocks.poll();
            Integer incomingIDHS = incomingCounterclock.ID;
            String direction = incomingCounterclock.direction;
            int hopCount = incomingCounterclock.hopCount;
            //checks if messages are heading outwards
            if(direction.equals("out")){
                //forwards any outward heading messages that haven't reached their target
                if((incomingIDHS > uniqueID) && hopCount > 1){
                    sendClocks.add(new Message(incomingIDHS, "out", hopCount - 1));
                }
                //returns any outward heading messages that have reached their target
                else if ((incomingIDHS > uniqueID) && hopCount == 1){
                    sendCounterclocks.add(new Message(incomingIDHS, "in", 1));
                }
                //messages has returned home
                else if (incomingIDHS == uniqueID){
                    status = "leader";
                }
            }
            //checks if message has returned back home
            if(direction.equals("in") && hopCount == 1){
                //sends the message forwards one
                if(incomingIDHS != uniqueID){
                    sendClocks.add(new Message(incomingIDHS, "in", 1));
                }
                //message has returned home
                else{
                    //only survives the next phase if both messages have returned
                    if(reached){
                        //the processor proceeds to the next phase
                        phase ++;
                        sendClocks.add(new Message(uniqueID, "out", (int) Math.pow(2, phase)));
                        sendCounterclocks.add(new Message(uniqueID, "out", (int) Math.pow(2, phase)));
                        reached = false;
                    }
                    else{
                        reached = true;
                    }
                }
            }
        }
        //checks all clockwise incoming messages
        while(!incomingClocks.isEmpty()){
            //saves values from message and removes it from the queue
            Message incomingClock = incomingClocks.poll();
            Integer incomingIDHS = incomingClock.ID;
            String direction = incomingClock.direction;
            int hopCount = incomingClock.hopCount;
            //if the message is on its way outwards
            if(direction.equals("out")){
                //forwards message if it has not yet reached its target
                if((incomingIDHS > uniqueID) && hopCount > 1){
                    sendCounterclocks.add(new Message(incomingIDHS, "out", hopCount -1));
                }
                //returns message if it has reached its target
                else if((incomingIDHS > uniqueID) && hopCount == 1){
                    sendClocks.add(new Message(incomingIDHS, "in", 1));
                }
                //message has returned home while heading outwards, it is the leader
                else if (incomingIDHS == uniqueID){
                    status = "leader";
                }
            }
            //checks if message has returned home
            if(direction.equals("in") && hopCount == 1){
                if(incomingIDHS != uniqueID){
                    sendCounterclocks.add(new Message(incomingIDHS, "in", 1));
                }
                else{
                    //checks if both messages have returned home
                    if(reached){
                        //the processor moves to the next phase
                        phase ++;
                        sendClocks.add(new Message(uniqueID, "out", (int) Math.pow(2, phase)));
                        sendCounterclocks.add(new Message(uniqueID, "out", (int) Math.pow(2, phase)));
                        reached = false;
                    }
                    else{
                        reached = true;
                    }
                }
            }
        }
        //proceeds to the next round
        round++;
    }
    public void assignNeighbors (Node nextNode, Node prevNode){
        this.nextNode = nextNode;
        this.prevNode = prevNode;
    }

    public void displayNodeInformation(){
        System.out.println("Node " + uniqueID + "=> Next: " + nextNode.uniqueID + "    Prev: " + prevNode.uniqueID + ",   Status: " + status);
    }
}

class Network {
    private List<Node> nodes = new ArrayList<>();
    

    public Network(int networkSize, String idOrder, List<Integer> uniqueIds){
        initialiseNetwork(networkSize, idOrder, uniqueIds);
    }

    public void initialiseNetwork (int networkSize, String idOrder, List<Integer> uniqueIDs){
        //creates a list of unique ideas and then shuffles them randomly
        //creates the nodes
        for (int i=1; i <= networkSize; i++){
            nodes.add(new Node(uniqueIDs.get(i-1)));
        }

        //assigns the neighbors
        nodes.get(0).assignNeighbors(nodes.get(1), nodes.get(networkSize-1));
        nodes.get(networkSize-1).assignNeighbors(nodes.get(0), nodes.get(networkSize-2));
        for (int i=1; i < networkSize-1; i++){
            nodes.get(i).assignNeighbors(nodes.get(i+1), nodes.get(i-1));
        }
    }

    public void runNetworkLCR (){
        boolean leaderFound = false;
        Integer leaderID = 0;
        while(!leaderFound){
            for(Node node : nodes){
                node.processMessagesLCR();
            }
            for(Node node : nodes){
                node.sendMessageLCR();
            }
            for(Node node : nodes){
                if(node.status.equals("leader")){
                    leaderID = node.uniqueID;
                    leaderFound = true;
                }
            }
        }
        for(Node node : nodes){
            node.leaderID = leaderID;
        }
        //counts the total number of messages exchanged in the system
        Integer messagesTotal = 0;
        boolean leaderIsKnownByAll = true;
        boolean singularLeaderFound = true;
        for(Node node : nodes){
            messagesTotal += node.numOfMessages;
            if(leaderID != node.leaderID){
                node.displayNodeInformation();
                leaderIsKnownByAll = false;
            }
            if(node.status.equals("leader") && node.uniqueID != leaderID){
                singularLeaderFound = false;
            }
            
        }
        System.out.println("LeaderID: " + leaderID);
        System.out.println("Rounds: " + (nodes.get(0).round-1));
        System.out.println("Messages: " + messagesTotal);
        System.out.println("Singular Leader Found: " + singularLeaderFound);
        System.out.println("Leader recognised: " + leaderIsKnownByAll);
        
    }
    //executes the HS algorithm
    public void runNetworkHS (){
        boolean leaderFound = false;
        Integer leaderID = 0;
        /*
        for(Node node : nodes){
            node.displayNodeInformation();
        } */
        while(!leaderFound){
            //processes the messages sent for each node in the system
            for(Node node : nodes){
                node.processMessagesHS();
                if(node.status.equals("leader")){
                    leaderFound = true;
                    leaderID = node.uniqueID;
                }
            }
            //sends the outgoing messages for each node
            for(Node node : nodes){
                node.sendMessageHS();
            }
        }
        for(Node node : nodes){
            node.leaderID = leaderID;
        }
        //counts the total number of messages exchanged in the system
        Integer messagesTotal = 0;
        boolean leaderIsKnownByAll = true;
        boolean singularLeaderFound = true;
        for(Node node : nodes){
            messagesTotal += node.numOfMessages;
            if(leaderID != node.leaderID){
                node.displayNodeInformation();
                leaderIsKnownByAll = false;
            }
            if(node.status.equals("leader") && node.uniqueID != leaderID){
                singularLeaderFound = false;
            }
            
        }
        System.out.println("LeaderID: " + leaderID);
        System.out.println("Rounds: " + (nodes.get(0).round-1));
        System.out.println("Messages: " + messagesTotal);
        System.out.println("Singular Leader Found: " + singularLeaderFound);
        System.out.println("Leader recognised: " + leaderIsKnownByAll);
        
    }
}

public class CA1part1 {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.println("Size of the network (int): ");
        String networkSize = scanner.nextLine();
        System.out.println("Leader election algorithm (lcr/hs/both): ");
        String algoType = scanner.nextLine();
        System.out.println("ID order (inorder/reverse/random): ");
        String idOrder = scanner.nextLine();
        scanner.close();
        List<Integer> uniqueIDs = new ArrayList<>();
        for (int i=1; i <= Integer.parseInt(networkSize); i++){
            uniqueIDs.add(i);
        }
        if(idOrder.equals("random")){
            Collections.shuffle(uniqueIDs);
        }
        if(idOrder.equals("reverse")){
            Collections.reverse(uniqueIDs);
        }

        if(algoType.equals("lcr")){
            System.out.println("LCR Algorithm statistics:");
            Network networkLCR = new Network(Integer.parseInt(networkSize), idOrder, uniqueIDs);
            networkLCR.runNetworkLCR();
        }
        else if (algoType.equals("hs")){
            System.out.println("HS Algorithm statistics:");
            Network networkHS = new Network(Integer.parseInt(networkSize), idOrder, uniqueIDs);
            networkHS.runNetworkHS();
        }
        else if (algoType.equals("both")){
            System.out.println("LCR Algorithm statistics:");
            Network networkLCR = new Network(Integer.parseInt(networkSize), idOrder, uniqueIDs);
            networkLCR.runNetworkLCR();
            System.out.println("");
            System.out.println("HS Algorithm statistics:");
            Network networkHS = new Network(Integer.parseInt(networkSize), idOrder, uniqueIDs);
            networkHS.runNetworkHS();
        }
        else{
            System.out.println("unrecognised input");
        }
    }
}