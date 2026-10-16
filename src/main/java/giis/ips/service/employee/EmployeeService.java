package giis.ips.service.employee;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.employee.NewEmployeeDto;

import java.util.List;

public interface EmployeeService {

    List<EmployeeDto> getAllActiveEmployees();

    long createEmployee(NewEmployeeDto newEmployee) throws ApplicationException;

    void deactivateEmployee(long employeeId) throws NotFoundException;
}
