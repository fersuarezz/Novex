package giis.ips.service.employee;

import giis.ips.domain.exception.ApplicationException;
import giis.ips.domain.exception.NotFoundException;
import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.employee.EmployeeDto;
import giis.ips.domain.model.employee.NewEmployeeDto;
import giis.ips.domain.model.employee.UpdateEmployeeDto;

import java.util.List;

public interface EmployeeService {

    EmployeeDto getEmployee(long id) throws NotFoundException;
    List<EmployeeDto> getAllActiveEmployees();

    long createEmployee(NewEmployeeDto newEmployee) throws ApplicationException;

    void deactivateEmployee(long employeeId) throws NotFoundException, ValidationException;

    void update(long id, UpdateEmployeeDto employee) throws NotFoundException, ValidationException;

    void deleteWorkday(long employeeId, long workdayId) throws NotFoundException, ValidationException;
}
