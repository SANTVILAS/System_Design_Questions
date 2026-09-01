package LLD01_Tic_Tac_Toe;


import java.util.Scanner;

class Player {
    private String name;
    private char symbol;

    public Player(String name, char symbol) {
        setName(name);
        setSymbol(symbol);
    }

    public void setName(String name) {
        if (name != null && !name.trim().isEmpty()) {
            this.name = name;
        }
    }

    public String getName() {
        return this.name;
    }


    public void setSymbol(char symbol) {
        if (symbol != '\0') {
            this.symbol = symbol;
        }
    }


    public char getSymbol() {
        return this.symbol;
    }
}


//This is Board class
//here we will do initialization og borad
class Board {

    //
    private char[][] board;
    private int boardSize = 3;
    private char p1Symbol, p2Symbol;
    private int count;


    public final static int PLAYER_1_WINS=1;
    public final static int PLAYER_2_WINS=2;
    public final static int DRAW=3;
    public final static int INCOMPLETE=4;
    public final static int INVALID=5;


    public Board(char p1Symbol, char p2Symbol) {
        board = new char[boardSize][boardSize];
        for (int i = 0; i < boardSize; i++) {
            for (int j = 0; j < boardSize; j++) {
                board[i][j] = '\0';
            }
        }
        this.p1Symbol = p1Symbol;
        this.p2Symbol = p2Symbol;

    }





}


//jisme game conduct hone wla hai
class TicTacToe { //this is manager class

    private Player player1;
    private Player player2;
    private Board board;


    public void startGame(){

        Scanner sc  = new Scanner(System.in);
        //player se input
         player1 = takePlayerInput(1);
         player2 = takePlayerInput(2);

         while(player1.getSymbol() ==player2.getSymbol()) {
             System.out.println("Symbol alredy taken poicj another suaym,bol ,Invalid player input.");
             char symbol=sc.nextLine().charAt(0);
             player2.setSymbol(symbol);
         }

         //create board

         board = new Board(player1.getSymbol(), player2.getSymbol());


        //conduct the game


        boolean player1Turn = true;
        int status = Board.INCOMPLETE;
        while(status==Board.INCOMPLETE || status==Board.INVALID){ //

            if(player1Turn){  //abhi kon se playter is turn hai

                System.out.println("Player 1's turn:"+player1.getName() +"s turn");
                System.out.println("Enter x coordinate: ");
                int x = sc.nextInt();
                System.out.println("Enter y coordinate: ");
                int y = sc.nextInt();

                //borad k andar move funbction ka implementation denege

                status =board.move(player1.getSymbol(),x,y);

                if(status != Board.INVALID){
                    System.out.println("Invalid move. Try again.");
                    player1Turn =false;
                    board.print();
                }
            }else{
                System.out.println("Player 2's turn:"+player2.getName() +"s turn");
                System.out.println("Enter x coordinate: ");
                int x = sc.nextInt();
                System.out.println("Enter y coordinate: ");
                int y = sc.nextInt();

                //borad k andar move funbction ka implementation denege

                status =board.move(player2.getSymbol(),x,y);

                if(status != Board.INVALID){
                    System.out.println("Invalid move. Try again.");
                    player1Turn = true;
                    board.print();
                }
            }


        }

    }

    private Player takePlayerInput(int num){

        Scanner sc = new Scanner(System.in);
        System.out.println("Enter name for Player " + num + ": ");
        String name = sc.nextLine();
        System.out.println("Enter symbol for Player " + num + ": ");
        char symbol = sc.next().charAt(0);
        sc.nextLine(); // Consume the newline character
        return new Player(name, symbol);
    }
}


public class Test {


}
