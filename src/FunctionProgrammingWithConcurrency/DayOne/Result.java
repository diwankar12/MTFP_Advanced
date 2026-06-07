package FunctionProgrammingWithConcurrency.DayOne;

public class Result<T>{

       final T value ;
       final Exception error ;
       final boolean success ;

    Result(T value)       { this.value=value; this.error=null; this.success=true; }
    Result(Exception e)   { this.value=null; this.error=e;    this.success=false; }


    public T getValue() {
        return value;
    }

    public Exception getError() {
        return error;
    }

    public boolean isSuccess() {
        return success;
    }
}
