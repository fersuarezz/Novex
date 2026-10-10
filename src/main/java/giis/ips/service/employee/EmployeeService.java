package giis.ips.service.employee;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.employee.NewEmployeeDto;

import java.util.List;

public interface EmployeeService {

    List<EmployeeDto> getAllActiveEmployees();

    long createEmployee(NewEmployeeDto newEmployee) throws ApplicationException;

    void deleteEmployee(long employeeId) throws ApplicationException;
}
