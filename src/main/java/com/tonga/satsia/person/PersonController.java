package com.tonga.satsia.person;

import com.tonga.satsia.presence.PresenceService;
import jakarta.validation.Valid;
import java.time.Clock;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/persons")
public class PersonController {
  private final PersonService persons;
  private final PresenceService presence;
  private final Clock clock;

  public PersonController(PersonService persons, PresenceService presence, Clock clock) {
    this.persons = persons;
    this.presence = presence;
    this.clock = clock;
  }

  @GetMapping
  public String list(@RequestParam(defaultValue = "") String search, Model model) {
    model.addAttribute("persons", persons.list(search));
    model.addAttribute("search", search);
    model.addAttribute("zone", clock.getZone());
    return "persons/list";
  }

  @GetMapping("/new")
  public String newForm(Model model) {
    model.addAttribute("personForm", new PersonForm());
    model.addAttribute("formAction", "/persons");
    model.addAttribute("formTitle", "Add person");
    return "persons/form";
  }

  @PostMapping
  public String create(
      @Valid @ModelAttribute("personForm") PersonForm form,
      BindingResult errors,
      Model model,
      RedirectAttributes redirect) {
    if (errors.hasErrors()) {
      return formWithError(model, "/persons", "Add person");
    }
    try {
      persons.create(form);
    } catch (DuplicatePersonException | DataIntegrityViolationException exception) {
      errors.reject("duplicate", "Code or card UID is already in use");
      return formWithError(model, "/persons", "Add person");
    }
    redirect.addFlashAttribute("notice", "Person added successfully.");
    return "redirect:/persons";
  }

  @GetMapping("/{id}")
  public String detail(@PathVariable long id, Model model) {
    model.addAttribute("person", persons.find(id));
    model.addAttribute("history", presence.personHistory(id));
    model.addAttribute("zone", clock.getZone());
    return "persons/detail";
  }

  @GetMapping("/{id}/edit")
  public String editForm(@PathVariable long id, Model model) {
    model.addAttribute("personForm", PersonForm.from(persons.find(id)));
    model.addAttribute("formTitle", "Edit person");
    model.addAttribute("formAction", "/persons/" + id + "/edit");
    return "persons/form";
  }

  @PostMapping("/{id}/edit")
  public String update(
      @PathVariable long id,
      @Valid @ModelAttribute("personForm") PersonForm form,
      BindingResult errors,
      Model model,
      RedirectAttributes redirect) {
    if (errors.hasErrors()) {
      return formWithError(model, "/persons/" + id + "/edit", "Edit person");
    }
    try {
      persons.update(id, form);
    } catch (DuplicatePersonException | DataIntegrityViolationException exception) {
      errors.reject("duplicate", "Code or card UID is already in use");
      return formWithError(model, "/persons/" + id + "/edit", "Edit person");
    }
    redirect.addFlashAttribute("notice", "Person updated successfully.");
    return "redirect:/persons/" + id;
  }

  @PostMapping("/{id}/delete")
  public String delete(@PathVariable long id, RedirectAttributes redirect) {
    persons.delete(id);
    redirect.addFlashAttribute("notice", "Person and their presence records were deleted.");
    return "redirect:/persons";
  }

  private String formWithError(Model model, String action, String title) {
    model.addAttribute("formAction", action);
    model.addAttribute("formTitle", title);
    return "persons/form";
  }
}
