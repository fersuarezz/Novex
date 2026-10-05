package giis.ips.service.employee;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.employee.NewEmployeeDto;

public interface EmployeeService {

    long createEmployee(NewEmployeeDto newEmployee) throws ApplicationException;

}
