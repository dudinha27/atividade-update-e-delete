package br.edu.catolica.ppi.service;

import br.edu.catolica.ppi.domain.Customer;
import br.edu.catolica.ppi.dto.CustomerDTO;
import br.edu.catolica.ppi.dto.PetDTO;
import br.edu.catolica.ppi.exception.AlreadyPetToCustomerException;
import br.edu.catolica.ppi.mapper.ContactMapper;
import br.edu.catolica.ppi.mapper.CustomerMapper;
import br.edu.catolica.ppi.mapper.PetMapper;
import br.edu.catolica.ppi.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static br.edu.catolica.ppi.constants.CustomerConstants.CUSTOMER_MESSAGE_PET_EXISTS_400;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomerService {

    private final PetService petService;
    private final PetMapper petMapper;
    private final CustomerMapper customerMapper;
    private final CustomerRepository customerRepository;
    private final ContactMapper contactMapper;


    public void save(CustomerDTO customerDTO) {
        var customer = customerRepository.findByCpfAndIsActiveTrue(customerDTO.getCpf());
        if (!customer.isPresent()) {
            customer = Optional.of(customerMapper.dtoToEntity(customerDTO));
        } else {
            existsPetToCustomer(customer.get(), customerDTO.getPetsDTO());
        }
        customerRepository.save(customer.get());
    }


    public CustomerDTO update(Long id, CustomerDTO customerDTO) {
        var customerOpt = customerRepository.findById(id);
        if (customerOpt.isEmpty()) {
            throw new RuntimeException("Customer não encontrado!");
        }

        var customer = customerOpt.get();


        customer.setName(customerDTO.getName());
        customer.setEmail(customerDTO.getEmail());
        customer.setCpf(customerDTO.getCpf());
        customer.setContact(contactMapper.dtoToEntity(customerDTO.getContactDTO()));


        existsPetToCustomer(customer, customerDTO.getPetsDTO());
        customer.setPets(petMapper.dtoToEntity(customerDTO.getPetsDTO()));

        customerRepository.save(customer);

        return CustomerDTO.builder()
                .name(customer.getName())
                .cpf(customer.getCpf())
                .email(customer.getEmail())
                .contactDTO(contactMapper.entityToDTOy(customer.getContact()))
                .active(customer.getIsActive())
                .petsDTO(petMapper.entityToDTO(customer.getPets()))
                .build();
    }

    public void changeStatus(Long id, boolean active) {
        var customerOpt = customerRepository.findById(id);
        if (customerOpt.isEmpty()) {
            throw new RuntimeException("Customer não encontrado!");
        }

        var customer = customerOpt.get();
        customer.setIsActive(active);
        customerRepository.save(customer);
    }

    public void existsPetToCustomer(Customer customer, Set<PetDTO> petsDTO) {
        if (verifyPetsToCustomer(customer, petsDTO)) {
            log.error("m=existsPetToCustomer, pets exists to customer with cpf = {} ", customer.getCpf());
            throw new AlreadyPetToCustomerException(CUSTOMER_MESSAGE_PET_EXISTS_400);
        }
        customer.getPets().addAll(petMapper.dtoToEntity(petsDTO));
    }

    private boolean verifyPetsToCustomer(Customer customer, Set<PetDTO> petDTO) {
        var petsName = petDTO.stream().map(PetDTO::getName)
                .collect(Collectors.toSet());
        return petService.existsPetToCustomer(customer.getId(), petsName);
    }

    public Page<CustomerDTO> findAll(Pageable pageable) {
        var customer = customerRepository.findAll(pageable);
        return customer.map(c -> CustomerDTO.builder()
                .name(c.getName())
                .cpf(c.getCpf())
                .email(c.getEmail())
                .contactDTO(contactMapper.entityToDTOy(c.getContact()))
                .active(c.getIsActive())
                .petsDTO(petMapper.entityToDTO(c.getPets()))
                .build()
        );
    }
}
