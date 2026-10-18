package giis.ips.domain.exception;

public class NotFoundException extends ApplicationException {
	private static final long serialVersionUID = 1L;

	public NotFoundException(String key, Object... args) {
		super(key, args);
	}

}
