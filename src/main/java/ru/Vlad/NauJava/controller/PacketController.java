package ru.Vlad.NauJava.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.rest.webmvc.ResourceNotFoundException;
import org.springframework.web.bind.annotation.*;
import ru.Vlad.NauJava.dao.PacketRepositoryCustom;
import ru.Vlad.NauJava.entity.Packet;
import ru.Vlad.NauJava.entity.User;
import ru.Vlad.NauJava.service.PacketServiceImpl;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * REST-контроллер поиска пакетов по коду публичной ссылки и по временному диапазону владельца.
 */
@RestController
@RequestMapping("/custom/packets")
public class PacketController {
    private final PacketServiceImpl packetService;

    /**
     * Создаёт REST-контроллер пакетов.
     *
     * @param packetRepositoryCustom пользовательский DAO-репозиторий
     * @param packetService          сервис пакетов
     */
    @Autowired
    public PacketController (PacketRepositoryCustom packetRepositoryCustom, PacketServiceImpl packetService) {
        this.packetService = packetService;
    }

    /**
     * Ищет пакет по коду публичной ссылки.
     *
     * @param shareLinkCode код публичной ссылки
     * @return найденный пакет
     */
    @GetMapping("/findByShareLinkCode")
    public Packet findByShareLinkCode(@RequestParam String shareLinkCode) {
        return packetService.findByShareLinkCode(shareLinkCode);
    }

    /**
     * Возвращает пакеты указанного владельца за заданный временной интервал.
     *
     * @param ownerId идентификатор владельца
     * @param start   начало интервала
     * @param end     конец интервала
     * @return список найденных пакетов
     */
    @GetMapping("/findByOwnerAndCreatedAtBetween")
    public List<Packet> findByOwnerAndCreatedAtBetween(@RequestParam Long ownerId, @RequestParam Instant start, @RequestParam Instant end) {
        return packetService.findByOwnerAndCreatedAtBetween(ownerId, start, end);
    }
}
