package giis.ips.domain.exception;

public class ApplicationException extends Exception {
	private static final long serialVersionUID = 1L;

	private final transient Object[] args;

	public ApplicationException(String key, Object... args) {
		super(key);
		this.args = args;
	}

	public String getKey() {
		return getMessage();
	}

	public Object[] getArgs() {
		return args;
	}
}